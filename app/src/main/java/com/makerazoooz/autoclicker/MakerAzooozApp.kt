package com.makerazoooz.autoclicker

import android.app.Application
import com.makerazoooz.autoclicker.overlay.OverlayController

class MakerAzooozApp : Application() {
    override fun onCreate() {
        super.onCreate()
        OverlayController.init(this)
    }
}
