package com.sumit.carassistant

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.car.app.CarAppService
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarColor
import androidx.car.app.model.Pane
import androidx.car.app.model.PaneTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.car.app.validation.HostValidator
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.Locale

class CarAssistantService : CarAppService() {

    override fun createHostValidator(): HostValidator {
        return HostValidator.ALLOW_ALL_HOSTS_VALIDATOR
    }

    override fun onCreateSession(): Session {
        return object : Session() {
            override fun onCreateScreen(intent: Intent): Screen {
                return MainCarScreen(carContext)
            }
        }
    }
}

class MainCarScreen(carContext: CarContext) : Screen(carContext), DefaultLifecycleObserver {

    companion object {
        private const val CHANNEL_ID = "car_assistant_talk_channel"
        private const val TALK_NOTIFICATION_ID = 1001
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val screenScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var hasSpokenInitialBrief = false
    private var audioStatus = "Initializing voice..."
    private var lastQuestion: String? = null
    private var lastAnswer: String? = null
    private var currentBrief: DriveBriefData = DriveBriefProvider.loadBrief(carContext)

    private val questionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == TalkActivity.ACTION_QUESTION_CAPTURED) {
                val error = intent.getStringExtra(TalkActivity.EXTRA_ERROR_MESSAGE)?.trim()
                if (!error.isNullOrEmpty()) {
                    audioStatus = error
                    invalidate()
                    return
                }
                val question = intent.getStringExtra(TalkActivity.EXTRA_SPOKEN_QUESTION)?.trim()
                if (!question.isNullOrEmpty()) {
                    handleSpokenQuestion(question)
                }
            }
        }
    }

    init {
        lifecycle.addObserver(this)
        createTalkChannel()
        ContextCompat.registerReceiver(
            carContext,
            questionReceiver,
            IntentFilter(TalkActivity.ACTION_QUESTION_CAPTURED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        tts = TextToSpeech(carContext) { status ->
            mainHandler.post {
                if (status == TextToSpeech.SUCCESS) {
                    tts?.language = Locale.getDefault()
                    tts?.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            mainHandler.post {
                                audioStatus = "Speaking response..."
                                invalidate()
                            }
                        }

                        override fun onDone(utteranceId: String?) {
                            mainHandler.post {
                                audioStatus = "Ready"
                                invalidate()
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            mainHandler.post {
                                audioStatus = "Voice playback error"
                                invalidate()
                            }
                        }
                    })
                    ttsReady = true
                    audioStatus = "Voice ready"
                    invalidate()
                    if (!hasSpokenInitialBrief) {
                        hasSpokenInitialBrief = true
                        speakText(currentBrief.toSpokenSummary(), "DRIVE_BRIEF")
                    }
                } else {
                    audioStatus = "TTS engine failed (code $status)"
                    invalidate()
                }
            }
        }
    }

    private fun createTalkChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Car Assistant Voice Prompt",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Opens microphone prompt on phone when Talk is tapped in car"
            }
            val manager = carContext.getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun launchSingleQuestionTalk() {
        tts?.stop()
        try {
            val talkIntent = Intent(carContext, TalkActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                carContext,
                0,
                talkIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(carContext, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .setContentTitle("Car Assistant")
                .setContentText("Tap to speak your question to Gemini")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            val manager = carContext.getSystemService(NotificationManager::class.java)
            manager?.notify(TALK_NOTIFICATION_ID, notification)

            audioStatus = "Tap 'Car Assistant' notification on S24+ mic"
            invalidate()
        } catch (e: Exception) {
            audioStatus = "Prompt error: ${e.message ?: "error"}"
            invalidate()
        }
    }

    private fun handleSpokenQuestion(question: String) {
        lastQuestion = question
        lastAnswer = "Thinking..."
        audioStatus = "Asking Gemini..."
        invalidate()

        screenScope.launch {
            val result = GeminiVoiceClient.askOnce(question, BuildConfig.GEMINI_API_KEY)
            result.onSuccess { answer ->
                lastAnswer = answer
                speakText(answer, "GEMINI_ANSWER")
            }.onFailure { error ->
                val fallback = "Could not reach Gemini: ${error.message ?: "error"}"
                lastAnswer = fallback
                audioStatus = fallback
                invalidate()
            }
        }
    }

    private fun speakText(text: String, utterancePrefix: String) {
        if (!ttsReady) {
            audioStatus = "Voice engine not ready"
            invalidate()
            return
        }
        audioStatus = "Speaking..."
        invalidate()
        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }
        tts?.speak(
            text,
            TextToSpeech.QUEUE_FLUSH,
            params,
            "${utterancePrefix}_${System.currentTimeMillis()}"
        )
    }

    @SuppressLint("NewApi")
    override fun onGetTemplate(): Template {
        currentBrief = DriveBriefProvider.loadBrief(carContext)

        val paneBuilder = Pane.Builder()
            .addRow(
                Row.Builder()
                    .setTitle("ETA Home: ${currentBrief.etaHomeText}")
                    .addText("Weather: ${currentBrief.weatherText}")
                    .build()
            )
            .addRow(
                Row.Builder()
                    .setTitle("Next Event")
                    .addText(currentBrief.nextEventText)
                    .build()
            )

        if (lastQuestion != null || lastAnswer != null) {
            paneBuilder.addRow(
                Row.Builder()
                    .setTitle("Q: ${lastQuestion.orEmpty()}")
                    .addText("A: ${lastAnswer.orEmpty()}")
                    .build()
            )
        }

        paneBuilder.addRow(
            Row.Builder()
                .setTitle("Audio Status")
                .addText(audioStatus)
                .build()
        )

        val talkAction = Action.Builder()
            .setTitle("Talk")
            .setBackgroundColor(CarColor.PRIMARY)
            .setOnClickListener {
                launchSingleQuestionTalk()
            }
            .build()

        val homeNavAction = Action.Builder()
            .setTitle("Home & Nav")
            .setOnClickListener {
                screenManager.push(
                    HomeScreen(carContext) { phrase ->
                        speakText(phrase, "HOME_CMD")
                    }
                )
            }
            .build()

        val replayHeaderAction = Action.Builder()
            .setTitle("Replay")
            .setOnClickListener {
                currentBrief = DriveBriefProvider.loadBrief(carContext)
                speakText(currentBrief.toSpokenSummary(), "DRIVE_BRIEF")
            }
            .build()

        paneBuilder.addAction(talkAction)
        paneBuilder.addAction(homeNavAction)

        return PaneTemplate.Builder(paneBuilder.build())
            .setTitle("Car Assistant")
            .setHeaderAction(Action.APP_ICON)
            .setActionStrip(
                ActionStrip.Builder()
                    .addAction(replayHeaderAction)
                    .build()
            )
            .build()
    }

    override fun onDestroy(owner: LifecycleOwner) {
        try {
            carContext.unregisterReceiver(questionReceiver)
        } catch (_: Exception) {
        }
        screenScope.cancel()
        mainHandler.removeCallbacksAndMessages(null)
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}