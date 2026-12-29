package com.group02.mobile

import android.app.Application

class NihonlishApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppCheckInitializer.install(this)
    }
}
