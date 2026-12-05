package com.bensalk.lgremote

import android.app.Application
import com.bensalk.lgremote.tv.TvManager

class LgRemoteApp : Application() {
    override fun onCreate() {
        super.onCreate()
        TvManager.init(this)
    }
}
