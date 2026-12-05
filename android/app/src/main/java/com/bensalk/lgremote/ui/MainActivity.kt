package com.bensalk.lgremote.ui

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.bensalk.lgremote.tv.TvManager
import com.bensalk.lgremote.ui.theme.LgTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        TvManager.init(this)
        setContent {
            LgTheme { AppRoot() }
        }
    }

    override fun onResume() {
        super.onResume()
        TvManager.autoConnect()
    }

    /** The phone's own volume buttons change the TV volume (can be turned off in Settings). */
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (TvManager.settings.value.volumeKeys && TvManager.state.value.connected) {
            when (keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    TvManager.volumeUp()
                    return true
                }
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    TvManager.volumeDown()
                    return true
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }
}
