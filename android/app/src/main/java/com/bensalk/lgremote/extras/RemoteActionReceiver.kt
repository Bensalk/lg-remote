package com.bensalk.lgremote.extras

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.bensalk.lgremote.tv.TvManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Receives button taps from the home-screen widget and the notification remote. */
class RemoteActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val command = intent.getStringExtra(EXTRA_COMMAND) ?: return
        TvManager.init(context)
        val result = goAsync()
        scope.launch {
            try {
                withTimeoutOrNull(9_000) { TvManager.runQuick(command) }
            } finally {
                result.finish()
            }
        }
    }

    companion object {
        private const val ACTION = "com.bensalk.lgremote.REMOTE_COMMAND"
        private const val EXTRA_COMMAND = "command"
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun pendingIntent(context: Context, command: String): PendingIntent {
            val intent = Intent(context, RemoteActionReceiver::class.java)
                .setAction(ACTION)
                .setData(Uri.parse("lgremote://command/$command"))
                .putExtra(EXTRA_COMMAND, command)
            return PendingIntent.getBroadcast(
                context,
                command.hashCode(),
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        }
    }
}
