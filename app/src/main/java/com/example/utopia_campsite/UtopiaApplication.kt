package com.example.utopia_campsite

import android.app.Application
import org.osmdroid.config.Configuration
/**
 * The app's Application class, created once when the app starts
 */
class UtopiaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // identify the app to OpenStreetMap's tile servers, and load osmdroid's saved settings
        Configuration.getInstance().apply {
            load(this@UtopiaApplication, getSharedPreferences("osmdroid", MODE_PRIVATE))
            userAgentValue = "UtopiaCampsite/1.0 (CMPUT301 student project)"
            additionalHttpRequestProperties["User-Agent"] = userAgentValue
                  }
    }
}