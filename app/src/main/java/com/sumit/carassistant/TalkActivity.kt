package com.sumit.carassistant

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import java.util.Locale

class TalkActivity : ComponentActivity() {

    companion object {
        const val EXTRA_SPOKEN_QUESTION = "extra_spoken_question"
        const val EXTRA_ERROR_MESSAGE = "extra_error_message"
        const val ACTION_QUESTION_CAPTURED = "com.sumit.carassistant.ACTION_QUESTION_CAPTURED"
    }

    private val speechLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spokenText = matches?.firstOrNull()?.trim()
            if (!spokenText.isNullOrEmpty()) {
                sendResultBroadcast(question = spokenText, error = null)
            } else {
                sendResultBroadcast(question = null, error = "Didn't catch that")
            }
        } else {
            sendResultBroadcast(question = null, error = "Speech canceled")
        }
        finish()
    }

    private fun sendResultBroadcast(question: String?, error: String?) {
        val broadcast = Intent(ACTION_QUESTION_CAPTURED).apply {
            setPackage(packageName)
            if (question != null) putExtra(EXTRA_SPOKEN_QUESTION, question)
            if (error != null) putExtra(EXTRA_ERROR_MESSAGE, error)
        }
        sendBroadcast(broadcast)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Ask Gemini one question...")
        }
        try {
            speechLauncher.launch(intent)
        } catch (e: Exception) {
            sendResultBroadcast(question = null, error = "Mic unavailable: ${e.message ?: "error"}")
            finish()
        }
    }
}