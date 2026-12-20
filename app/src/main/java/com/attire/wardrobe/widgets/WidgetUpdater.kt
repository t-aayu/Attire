package com.attire.wardrobe.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.attire.wardrobe.AttireApplication
import com.attire.wardrobe.MainActivity
import com.attire.wardrobe.R
import com.attire.wardrobe.notifications.NotificationActionReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate

object WidgetUpdater {
    fun refreshAll(context: Context) {
        val appContext = context.applicationContext
        val mgr = AppWidgetManager.getInstance(appContext)
        val compactIds = mgr.getAppWidgetIds(ComponentName(appContext, AttireCompactWidgetProvider::class.java))
        val outfitIds = mgr.getAppWidgetIds(ComponentName(appContext, AttireOutfitWidgetProvider::class.java))
        if (compactIds.isEmpty() && outfitIds.isEmpty()) return

        CoroutineScope(Dispatchers.IO).launch {
            val container = (appContext as AttireApplication).container
            val prefs = container.appearancePreferencesRepository.preferencesFlow.first()
            val todayIso = LocalDate.now().toString()
            val selection = container.selectedOutfitRepository.getForDateAndSegment(todayIso, prefs.lastSegment)
            val wornToday = container.wearHistoryRepository.observeRecordsForDate(todayIso).first()
            val garments = container.wardrobeRepository.observeActiveGarmentsWithPhotos().first()
                .associate { it.garment.id to it.garment }
            val templates = container.dressTemplateRepository.observeActiveTemplates().first()
            val tplName = templates.firstOrNull { it.id == (selection?.context?.templateId ?: prefs.lastTemplateId) }?.name
                ?: templates.firstOrNull { it.isDefault }?.name
            val locations = container.weatherRepository.observeSavedLocations().first()
            val defaultLoc = locations.firstOrNull { it.isDefault } ?: locations.firstOrNull()
            val cachedWeather = defaultLoc?.let { container.weatherRepository.getCachedForecast(it.id) }

            val state = WidgetStateBuilder.build(
                selection = selection,
                wornToday = wornToday,
                garmentsById = garments,
                templateName = tplName,
                weatherTempC = selection?.context?.weather?.effectiveTempC ?: cachedWeather?.current?.tempC,
                weatherIsStale = selection?.context?.weather?.isStale ?: false,
                privacyMode = prefs.widgetPrivacyMode
            )

            val openTodayIntent = MainActivity.launchIntent(appContext, MainActivity.EXTRA_TARGET_TODAY)
            val openPending = PendingIntent.getActivity(
                appContext, 201, openTodayIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val regenIntent = Intent(appContext, NotificationActionReceiver::class.java).apply {
                action = NotificationActionReceiver.ACTION_REGENERATE_TODAY
            }
            val regenPending = PendingIntent.getBroadcast(
                appContext, 202, regenIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            compactIds.forEach { id ->
                val rv = RemoteViews(appContext.packageName, R.layout.widget_attire_compact).apply {
                    setTextViewText(R.id.widget_compact_title, state.title)
                    setTextViewText(R.id.widget_compact_meta, "${state.dressCodeLabel} • ${state.weatherLabel}")
                    setTextViewText(R.id.widget_compact_items, state.garmentLines.take(2).joinToString("\n"))
                    setOnClickPendingIntent(R.id.widget_compact_root, openPending)
                }
                mgr.updateAppWidget(id, rv)
            }

            outfitIds.forEach { id ->
                val rv = RemoteViews(appContext.packageName, R.layout.widget_attire_outfit).apply {
                    setTextViewText(R.id.widget_outfit_title, state.title)
                    setTextViewText(R.id.widget_outfit_meta, "${state.dressCodeLabel} • ${state.weatherLabel}")
                    setTextViewText(R.id.widget_outfit_items, state.garmentLines.joinToString(" · "))
                    setTextViewText(R.id.widget_outfit_footnote, state.statusFootnote)
                    setOnClickPendingIntent(R.id.widget_outfit_root, openPending)
                    setOnClickPendingIntent(R.id.widget_outfit_view_btn, openPending)
                    setOnClickPendingIntent(R.id.widget_outfit_regen_btn, regenPending)
                }
                mgr.updateAppWidget(id, rv)
            }
        }
    }
}

class AttireCompactWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdater.refreshAll(context)
    }
}

class AttireOutfitWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdater.refreshAll(context)
    }
}
