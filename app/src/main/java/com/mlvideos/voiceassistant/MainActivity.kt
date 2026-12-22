package com.mlvideos.voiceassistant

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Voice Assistant MVP.
 *
 * Нажимаешь кнопку -> говоришь команду -> ассистент отвечает голосом.
 * Команды: время, дата, привет, открой YouTube/Google, найди <запрос>.
 */
class MainActivity : Activity(), TextToSpeech.OnInitListener {

    private lateinit var statusText: TextView
    private lateinit var historyText: TextView
    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var ttsReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        textToSpeech = TextToSpeech(this, this)
        setContentView(buildUi())
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQUEST_AUDIO)
        }
    }

    private fun buildUi(): ScrollView {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(48, 64, 48, 48)
        }
        root.addView(TextView(this).apply {
            text = "Voice Assistant"
            textSize = 28f
            gravity = Gravity.CENTER
        })
        statusText = TextView(this).apply {
            text = "Нажми кнопку и скажи команду"
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 24)
        }
        root.addView(statusText)
        root.addView(Button(this).apply {
            text = "🎙 Сказать команду"
            textSize = 18f
            setOnClickListener { startListening() }
        })
        historyText = TextView(this).apply {
            textSize = 15f
            setPadding(0, 32, 0, 0)
        }
        root.addView(historyText)
        return ScrollView(this).apply { addView(root) }
    }

    private fun startListening() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQUEST_AUDIO)
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            reply("Распознавание речи на этом устройстве недоступно")
            return
        }
        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    statusText.text = "Слушаю…"
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    statusText.text = "Думаю…"
                }
                override fun onError(error: Int) {
                    statusText.text = "Не расслышал, попробуй ещё раз"
                }
                override fun onResults(results: Bundle?) {
                    val spoken = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                    if (spoken.isNullOrBlank()) {
                        statusText.text = "Не расслышал, попробуй ещё раз"
                    } else {
                        handleCommand(spoken)
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }
        speechRecognizer?.startListening(intent)
    }

    private fun handleCommand(raw: String) {
        val command = raw.lowercase(Locale("ru"))
        val answer = when {
            "врем" in command -> {
                val time = SimpleDateFormat("HH:mm", Locale("ru")).format(Date())
                "Сейчас $time"
            }
            "дат" in command || "число" in command -> {
                val date = SimpleDateFormat("d MMMM yyyy", Locale("ru")).format(Date())
                "Сегодня $date"
            }
            "привет" in command -> "Привет! Чем помочь?"
            "как дела" in command -> "Отлично, готов выполнять команды"
            "youtube" in command || "ютуб" in command -> {
                openUrl("https://www.youtube.com")
                "Открываю YouTube"
            }
            "google" in command || "гугл" in command -> {
                openUrl("https://www.google.com")
                "Открываю Google"
            }
            command.startsWith("найди ") || command.startsWith("поиск ") -> {
                val query = command.substringAfter(' ').trim()
                openUrl("https://www.google.com/search?q=" + Uri.encode(query))
                "Ищу: $query"
            }
            else -> "Пока не умею такую команду: $raw"
        }
        historyText.text = "Ты: $raw\nАссистент: $answer\n\n" + historyText.text
        reply(answer)
    }

    private fun openUrl(url: String) {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    private fun reply(text: String) {
        statusText.text = text
        if (ttsReady) {
            textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "reply")
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            textToSpeech?.language = Locale("ru")
            ttsReady = true
        }
    }

    override fun onDestroy() {
        speechRecognizer?.destroy()
        textToSpeech?.shutdown()
        super.onDestroy()
    }

    companion object {
        private const val REQUEST_AUDIO = 1
    }
}
