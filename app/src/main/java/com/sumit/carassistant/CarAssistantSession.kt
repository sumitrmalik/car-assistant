package com.sumit.carassistant

import android.content.Intent
import androidx.car.app.Session

class CarAssistantSession : Session() {

    override fun onCreateScreen(intent: Intent): androidx.car.app.Screen =
        HomeScreen(carContext) {}
}