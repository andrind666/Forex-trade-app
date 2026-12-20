package com.example

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Hilt root application class.
 * Note: Firebase App Check is intentionally NOT initialized here; it runs inside
 * MainActivity.onCreate() with the launch Intent per Firebase AI Logic requirements.
 */
@HiltAndroidApp
class AiForexApplication : Application()
