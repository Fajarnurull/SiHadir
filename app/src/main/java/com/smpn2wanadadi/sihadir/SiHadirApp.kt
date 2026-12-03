package com.smpn2wanadadi.sihadir

import android.app.Application
import com.google.firebase.FirebaseApp

class SiHadirApp : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
    }
}
