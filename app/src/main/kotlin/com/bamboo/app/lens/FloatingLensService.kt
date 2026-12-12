package com.bamboo.app.lens

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.view.Display
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import com.bamboo.app.BambooApplication
import com.bamboo.app.MainActivity
import com.bamboo.app.R
import com.bamboo.app.assist.AssistContract
import com.bamboo.app.data.ScanSource
import kotlin.math.abs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * An opt-in floating read button. The accessibility service draws the button with an
 * accessibility overlay (no draw-over-other-apps permission) and captures the display only
 * after the reader taps it. OCR and persistence happen locally in the app process.
 */
class FloatingLensService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var windowManager: WindowManager? = null
    private var bubble: TextView? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var bubbleSize = 0
    private var scanning = false

    override fun onServiceConnected() {
        super.onServiceConnected()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            Toast.makeText(this, "Floating lens needs Android 11 or newer.", Toast.LENGTH_LONG).show()
            return
        }
        addBubble()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (scanning) return
        val packageName = event?.packageName?.toString() ?: return
        val view = bubble ?: return
        view.visibility = if (packageName == this.packageName) View.INVISIBLE else View.VISIBLE
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        removeBubble()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        removeBubble()
        scope.cancel()
        super.onDestroy()
    }

    private fun addBubble() {
        removeBubble()
        val manager = getSystemService(WINDOW_SERVICE) as WindowManager
        val size = dp(58)
        val metrics = resources.displayMetrics
        val circle = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(ContextCompat.getColor(this@FloatingLensService, R.color.bamboo_green))
        }
        val view = TextView(this).apply {
            text = "读"
            setTextColor(Color.WHITE)
            textSize = 24f
            gravity = Gravity.CENTER
            background = RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), circle, null)
            elevation = dp(8).toFloat()
            contentDescription = getString(R.string.floating_lens_bubble_description)
            isClickable = true
            setOnTouchListener(DragListener())
        }
        val params = WindowManager.LayoutParams(
            size,
            size,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = metrics.widthPixels - size - dp(10)
            y = (metrics.heightPixels * 0.35f).toInt()
        }
        runCatching { manager.addView(view, params) }
            .onSuccess {
                windowManager = manager
                bubble = view
                bubbleParams = params
                bubbleSize = size
            }
    }

    private fun removeBubble() {
        val view = bubble ?: return
        runCatching { windowManager?.removeView(view) }
        bubble = null
        bubbleParams = null
        windowManager = null
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun scanScreen() {
        if (scanning) return
        scanning = true
        bubble?.apply {
            visibility = View.INVISIBLE
            text = "…"
        }
        Toast.makeText(this, "Reading the screen…", Toast.LENGTH_SHORT).show()
        bubble?.postOnAnimation { captureScreen() } ?: captureScreen()
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun captureScreen() {
        takeScreenshot(
            Display.DEFAULT_DISPLAY,
            ContextCompat.getMainExecutor(this),
            object : TakeScreenshotCallback {
                override fun onSuccess(screenshot: ScreenshotResult) {
                    bubble?.visibility = View.VISIBLE
                    bubble?.text = "…"
                    bubble?.alpha = 0.75f
                    var software: Bitmap? = null
                    try {
                        val hardware = Bitmap.wrapHardwareBuffer(
                            screenshot.hardwareBuffer,
                            screenshot.colorSpace,
                        )
                        software = hardware?.copy(Bitmap.Config.ARGB_8888, false)
                    } finally {
                        screenshot.hardwareBuffer.close()
                    }
                    val bitmap = software
                    if (bitmap == null) {
                        finishScan("The screen could not be read.")
                        return
                    }
                    val container = (application as BambooApplication).container
                    scope.launch {
                        try {
                            val scan = container.scanRepository.scan(bitmap, ScanSource.Lens)
                            Toast.makeText(
                                this@FloatingLensService,
                                "Opening the page…",
                                Toast.LENGTH_SHORT,
                            ).show()
                            startActivity(
                                Intent(this@FloatingLensService, MainActivity::class.java).apply {
                                    addFlags(
                                        Intent.FLAG_ACTIVITY_NEW_TASK or
                                            Intent.FLAG_ACTIVITY_SINGLE_TOP,
                                    )
                                    putExtra(AssistContract.EXTRA_OPEN_SCAN_ID, scan.id)
                                },
                            )
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (error: Throwable) {
                            finishScan(error.message ?: "The page could not be read.")
                        } finally {
                            if (scanning) finishScan(null)
                        }
                    }
                }

                override fun onFailure(errorCode: Int) {
                    bubble?.visibility = View.VISIBLE
                    finishScan("The screen could not be captured.")
                }
            },
        )
    }

    private fun finishScan(message: String?) {
        scanning = false
        bubble?.apply {
            text = "读"
            alpha = 1f
            visibility = View.VISIBLE
        }
        if (message != null) {
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        }
    }

    private inner class DragListener : View.OnTouchListener {
        private var startX = 0
        private var startY = 0
        private var touchX = 0f
        private var touchY = 0f
        private var dragging = false
        private val touchSlop = ViewConfiguration.get(this@FloatingLensService).scaledTouchSlop

        override fun onTouch(view: View, event: MotionEvent): Boolean {
            val params = bubbleParams ?: return false
            return when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    dragging = false
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - touchX
                    val dy = event.rawY - touchY
                    if (!dragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                        dragging = true
                    }
                    if (dragging) {
                        val metrics = resources.displayMetrics
                        params.x = (startX + dx).toInt()
                            .coerceIn(0, (metrics.widthPixels - bubbleSize).coerceAtLeast(0))
                        params.y = (startY + dy).toInt()
                            .coerceIn(0, (metrics.heightPixels - bubbleSize).coerceAtLeast(0))
                        runCatching { windowManager?.updateViewLayout(view, params) }
                    }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    if (!dragging) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) scanScreen()
                    }
                    true
                }

                MotionEvent.ACTION_CANCEL -> true
                else -> false
            }
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        fun isEnabled(context: Context): Boolean {
            return runCatching {
                val manager = context.getSystemService(Context.ACCESSIBILITY_SERVICE)
                    as? AccessibilityManager ?: return@runCatching false
                val expected = ComponentName(context, FloatingLensService::class.java)
                manager.getEnabledAccessibilityServiceList(
                    AccessibilityServiceInfo.FEEDBACK_ALL_MASK,
                ).any { service ->
                    ComponentName.unflattenFromString(service.id) == expected
                }
            }.getOrDefault(false)
        }
    }
}
