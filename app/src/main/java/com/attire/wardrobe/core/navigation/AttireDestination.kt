package com.attire.wardrobe.core.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Today
import androidx.compose.ui.graphics.vector.ImageVector

enum class PrimaryDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    TODAY("today", "Today", Icons.Outlined.Today),
    WARDROBE("wardrobe", "Wardrobe", Icons.Outlined.Checkroom),
    PLANNER("planner", "Planner", Icons.Outlined.CalendarMonth),
    HISTORY("history", "History", Icons.Outlined.History)
}

object AttireRoutes {
    const val SETTINGS = "settings"
    const val GARMENT_ADD = "garment/add"
    const val GARMENT_EDIT = "garment/edit/{garmentId}"
    const val GARMENT_DETAILS = "garment/details/{garmentId}"
    const val GARMENT_SETS = "garment/sets"
    const val TEMPLATES = "dress_templates"
    const val MANUAL_BUILDER = "manual_builder"
    const val WEATHER_SETTINGS = "weather_settings"
    const val LAUNDRY = "laundry"
    const val FAVOURITE_OUTFITS = "favourite_outfits"
    const val AUTOMATION_SETTINGS = "automation_settings"
    const val BACKUP_RESTORE = "backup_restore"
    const val TRAVEL = "travel"
    const val WARDROBE_INSIGHTS = "wardrobe_insights"
    const val RULE_MANAGEMENT = "rule_management"
    const val RULEBOOK = "rulebook?ruleId={ruleId}"
    const val DRESS_SCHEDULES = "dress_schedules"
    const val SCHEDULE_IMPORT = "schedule_import"
    const val APP_HEALTH = "app_health"
    const val ABOUT = "about"

    fun garmentEdit(garmentId: String): String = "garment/edit/$garmentId"
    fun garmentDetails(garmentId: String): String = "garment/details/$garmentId"
    fun rulebook(ruleId: String? = null): String =
        if (ruleId.isNullOrBlank()) "rulebook" else "rulebook?ruleId=$ruleId"
}
