package com.l0gic0l.phonograph

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.view.View
import android.widget.RemoteViews

/** The second name of the main screen in the manifest. Only this app and the system can open it, so no other app can start the microphone. */
const val RECORD_DOOR = "com.l0gic0l.phonograph.Record"

private fun Context.toRecord(): PendingIntent = PendingIntent.getActivity(
    this, 0,
    Intent().setClassName(this, RECORD_DOOR).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
)

/** Opens the app recording, from the quick settings. A locked phone asks to be unlocked first. */
class RecordTile : TileService() {
    override fun onStartListening() {
        qsTile?.run { state = Tile.STATE_INACTIVE; updateTile() }
    }

    override fun onClick() {
        if (isLocked) unlockAndRun(::open) else open()
    }

    @Suppress("DEPRECATION", "StartActivityAndCollapseDeprecated")
    private fun open() {
        if (Build.VERSION.SDK_INT >= 34) startActivityAndCollapse(toRecord())
        else startActivityAndCollapse(Intent().setClassName(this, RECORD_DOOR).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP))
    }
}

/** The same as a button on the home screen. In a single cell only the microphone has room. */
class RecordWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = ids.forEach { draw(context, manager, it, manager.getAppWidgetOptions(it)) }
    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) = draw(context, manager, id, options)

    private fun draw(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) {
        val wide = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 120)
        manager.updateAppWidget(id, RemoteViews(context.packageName, R.layout.widget_record).apply {
            setViewVisibility(R.id.label, if (wide in 1..109) View.GONE else View.VISIBLE)
            setOnClickPendingIntent(android.R.id.background, context.toRecord())
        })
    }
}
