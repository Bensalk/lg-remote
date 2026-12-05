package com.bensalk.lgremote.extras

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.bensalk.lgremote.R

/** Home-screen widget with the main remote buttons. */
class RemoteWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val views = RemoteViews(context.packageName, R.layout.widget_remote)
        val buttons = mapOf(
            R.id.w_power to "power",
            R.id.w_mute to "mute",
            R.id.w_home to "home",
            R.id.w_back to "back",
            R.id.w_voldown to "voldown",
            R.id.w_volup to "volup",
            R.id.w_up to "up",
            R.id.w_down to "down",
            R.id.w_left to "left",
            R.id.w_right to "right",
            R.id.w_ok to "ok",
            R.id.w_chdown to "chdown",
            R.id.w_chup to "chup",
        )
        buttons.forEach { (id, command) ->
            views.setOnClickPendingIntent(id, RemoteActionReceiver.pendingIntent(context, command))
        }
        appWidgetIds.forEach { appWidgetManager.updateAppWidget(it, views) }
    }
}
