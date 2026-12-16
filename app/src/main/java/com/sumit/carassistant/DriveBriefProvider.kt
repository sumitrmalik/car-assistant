package com.sumit.carassistant

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DriveBriefData(
    val nextEventText: String,
    val weatherText: String,
    val etaHomeText: String
) {
    fun toDisplaySummary(): String {
        return buildString {
            appendLine("ETA Home: $etaHomeText")
            appendLine("Weather: $weatherText")
            append("Next Event: $nextEventText")
        }
    }

    fun toSpokenSummary(): String {
        return "Here is your drive brief. Estimated time to home is $etaHomeText. " +
                "Weather is $weatherText. " +
                "Your next calendar event: $nextEventText."
    }
}

object DriveBriefProvider {

    fun loadBrief(context: Context): DriveBriefData {
        val nextEvent = getNextCalendarEvent(context)
        // Weather & live traffic ETA will connect to live APIs in the next step;
        // using local Panipat/Haryana baseline values for initial TTS & display testing.
        val weather = "Clear, 14 degrees"
        val etaHome = "25 minutes via NH-44"
        return DriveBriefData(
            nextEventText = nextEvent,
            weatherText = weather,
            etaHomeText = etaHome
        )
    }

    private fun getNextCalendarEvent(context: Context): String {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasPermission) {
            return "Calendar permission not granted on phone yet"
        }

        val now = System.currentTimeMillis()
        val endWindow = now + 24L * 60 * 60 * 1000 // Next 24 hours
        val projection = arrayOf(
            CalendarContract.Events.TITLE,
            CalendarContract.Events.DTSTART
        )
        val selection = "${CalendarContract.Events.DTSTART} >= ? AND ${CalendarContract.Events.DTSTART} <= ?"
        val selectionArgs = arrayOf(now.toString(), endWindow.toString())
        val sortOrder = "${CalendarContract.Events.DTSTART} ASC"

        return try {
            context.contentResolver.query(
                CalendarContract.Events.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val title = cursor.getString(0) ?: "Untitled event"
                    val startMillis = cursor.getLong(1)
                    val timeStr = SimpleDateFormat("h:mm a", Locale.getDefault())
                        .format(Date(startMillis))
                    "$title at $timeStr"
                } else {
                    "No events in the next 24 hours"
                }
            } ?: "No upcoming events found"
        } catch (e: Exception) {
            "Unable to read calendar"
        }
    }
}