package com.bamboo.app

import android.app.Application

class BambooApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
