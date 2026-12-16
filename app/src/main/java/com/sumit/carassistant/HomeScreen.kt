package com.sumit.carassistant

import android.app.SearchManager
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.car.app.CarContext
import androidx.car.app.CarToast
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template

data class SmartControlItem(
    val title: String,
    val subtitle: String,
    val assistantPhrase: String
)

class HomeScreen(
    carContext: CarContext,
    private val onSpeakCommand: (String) -> Unit
) : Screen(carContext) {

    private val controls = listOf(
        SmartControlItem(
            title = "Switch 1 L (Laptop Charger)",
            subtitle = "Toggle Wipro smart plug Switch 1 L",
            assistantPhrase = "Turn on Switch 1 L"
        ),
        SmartControlItem(
            title = "Office Light",
            subtitle = "Turn on office lighting",
            assistantPhrase = "Turn on Office light"
        ),
        SmartControlItem(
            title = "AC Smart Plug",
            subtitle = "Pre-cool room before arriving home",
            assistantPhrase = "Turn on AC smart plug"
        ),
        SmartControlItem(
            title = "Ground Lights",
            subtitle = "Switch on exterior ground lights",
            assistantPhrase = "Turn on Ground lights"
        ),
        SmartControlItem(
            title = "Arriving Home Routine",
            subtitle = "Run Google Home arrival routine",
            assistantPhrase = "Activate arriving home routine"
        )
    )

    private fun startNavigationHome() {
        val query = Uri.encode(BuildConfig.HOME_NAV_QUERY)
        val navIntent = Intent(
            CarContext.ACTION_NAVIGATE,
            Uri.parse("geo:0,0?q=$query")
        )
        try {
            carContext.startCarApp(navIntent)
        } catch (e: Exception) {
            CarToast.makeText(
                carContext,
                "Navigation error: ${e.message ?: "unable to start"}",
                CarToast.LENGTH_LONG
            ).show()
        }
    }

    private fun triggerSmartControl(item: SmartControlItem) {
        onSpeakCommand("Sending ${item.assistantPhrase}")

        // Attempt to open Google Home or Google voice search action on the phone
        val homePackageIntent = carContext.packageManager.getLaunchIntentForPackage("com.google.android.apps.chromecast.app")
        val voiceActionIntent = Intent(RecognizerIntent.ACTION_WEB_SEARCH).apply {
            putExtra(SearchManager.QUERY, item.assistantPhrase)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        try {
            if (homePackageIntent != null) {
                homePackageIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                carContext.startActivity(homePackageIntent)
                CarToast.makeText(
                    carContext,
                    "Opened Google Home for: ${item.title}",
                    CarToast.LENGTH_SHORT
                ).show()
            } else {
                carContext.startActivity(voiceActionIntent)
                CarToast.makeText(
                    carContext,
                    "Triggered: ${item.assistantPhrase}",
                    CarToast.LENGTH_SHORT
                ).show()
            }
        } catch (_: Exception) {
            CarToast.makeText(
                carContext,
                "Check Google Home app on S24+ for: ${item.title}",
                CarToast.LENGTH_LONG
            ).show()
        }
    }

    override fun onGetTemplate(): Template {
        val itemListBuilder = ItemList.Builder()

        itemListBuilder.addItem(
            Row.Builder()
                .setTitle("Take Me Home")
                .addText("Start turn-by-turn navigation to ${BuildConfig.HOME_NAV_QUERY}")
                .setOnClickListener {
                    startNavigationHome()
                }
                .build()
        )

        controls.forEach { item ->
            itemListBuilder.addItem(
                Row.Builder()
                    .setTitle(item.title)
                    .addText(item.subtitle)
                    .setOnClickListener {
                        triggerSmartControl(item)
                    }
                    .build()
            )
        }

        return ListTemplate.Builder()
            .setTitle("Home & Navigation")
            .setHeaderAction(Action.BACK)
            .setSingleList(itemListBuilder.build())
            .build()
    }
}