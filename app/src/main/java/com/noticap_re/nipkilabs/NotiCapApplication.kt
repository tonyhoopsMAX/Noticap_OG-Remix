package com.noticap_re.nipkilabs

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp

class NotiCapApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        runCatching {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
        }.onFailure { e ->
            Log.w("NotiCapApplication", "Firebase auto-init skipped or unavailable", e)
        }
    }
}
