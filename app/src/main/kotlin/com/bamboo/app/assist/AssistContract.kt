package com.bamboo.app.assist

object AssistContract {
    const val EXTRA_LENS_IMAGE = "com.bamboo.app.extra.LENS_IMAGE"
    const val EXTRA_LENS_TEXT = "com.bamboo.app.extra.LENS_TEXT"
    const val EXTRA_OPEN_SCAN_ID = "com.bamboo.app.extra.OPEN_SCAN_ID"

    data class LensRequest(
        val token: String,
        val imagePath: String?,
        val text: String?,
    )

    data class OpenScanRequest(
        val token: String,
        val scanId: String,
    )
}
