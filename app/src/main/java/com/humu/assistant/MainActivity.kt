package com.humu.assistant

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var pendingCall: String? = null
    private var pendingSmsNumber: String? = null
    private var pendingSmsText: String? = null
    private lateinit var status: TextView
    private lateinit var numberInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        buildUi()
    }

    private fun buildUi() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 40, 28, 28)
        }
        val heading = TextView(this).apply {
            text = "H U M U\nহুমু"
            textSize = 32f
            gravity = Gravity.CENTER
        }
        status = TextView(this).apply {
            text = "আমি প্রস্তুত। মাইক্রোফোন চাপুন এবং বাংলায় বলুন।"
            textSize = 17f
            gravity = Gravity.CENTER
            setPadding(0, 30, 0, 24)
        }
        numberInput = EditText(this).apply {
            hint = "কল/SMS-এর ফোন নম্বর"
            inputType = 3
        }
        val mic = Button(this).apply {
            text = "🎙 কথা বলুন"
            setOnClickListener { listen() }
        }
        val help = Button(this).apply {
            text = "কমান্ডের উদাহরণ"
            setOnClickListener {
                speak("বলতে পারেন: সময় কত, আজ কত তারিখ, ইউটিউব খোলো, গুগল খোলো, অথবা এই নম্বরে কল করো।")
            }
        }
        layout.addView(heading)
        layout.addView(status)
        layout.addView(numberInput)
        layout.addView(mic)
        layout.addView(help)
        setContentView(layout)
    }

    override fun onInit(result: Int) {
        if (result == TextToSpeech.SUCCESS) {
            val bn = tts?.setLanguage(Locale("bn", "BD")) ?: TextToSpeech.LANG_NOT_SUPPORTED
            if (bn == TextToSpeech.LANG_MISSING_DATA || bn == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.setLanguage(Locale.US)
            }
        }
    }

    private fun speak(message: String) {
        status.text = message
        tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "humu_reply")
    }

    private fun listen() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            speak("এই ফোনে Speech Recognition পাওয়া যাচ্ছে না।")
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "HUMU-কে নির্দেশ দিন")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        try {
            startActivityForResult(intent, 100)
        } catch (_: Exception) {
            speak("ভয়েস ইনপুট চালু করা যায়নি।")
        }
    }

    @Deprecated("Legacy activity result API for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 100 && resultCode == RESULT_OK) {
            val heard = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            status.text = "আপনি বলেছেন: $heard"
            handleCommand(heard.lowercase(Locale.ROOT))
        }
    }

    private fun handleCommand(command: String) {
        when {
            command.contains("সময়") || command.contains("time") -> {
                val value = SimpleDateFormat("hh:mm a", Locale("bn", "BD")).format(Date())
                speak("এখন সময় $value")
            }
            command.contains("তারিখ") || command.contains("date") -> {
                val value = SimpleDateFormat("dd MMMM yyyy", Locale("bn", "BD")).format(Date())
                speak("আজকের তারিখ $value")
            }
            command.contains("ইউটিউব") || command.contains("youtube") -> openWeb("https://www.youtube.com", "ইউটিউব খুলছি।")
            command.contains("গুগল") || command.contains("google") -> openWeb("https://www.google.com", "গুগল খুলছি।")
            command.contains("কল") || command.contains("call") -> {
                val number = numberInput.text.toString().trim()
                if (number.isBlank()) speak("আগে নম্বরের ঘরে ফোন নম্বর লিখুন।") else confirmCall(number)
            }
            command.contains("এসএমএস") || command.contains("মেসেজ") || command.contains("sms") -> {
                val number = numberInput.text.toString().trim()
                if (number.isBlank()) speak("আগে নম্বরের ঘরে ফোন নম্বর লিখুন।")
                else {
                    val messageBox = EditText(this).apply { hint = "যে মেসেজ পাঠাবেন লিখুন" }
                    AlertDialog.Builder(this).setTitle("SMS লিখুন").setView(messageBox)
                        .setPositiveButton("পরবর্তী") { _, _ -> confirmSms(number, messageBox.text.toString()) }
                        .setNegativeButton("বাতিল", null).show()
                }
            }
            command.contains("বন্ধ") || command.contains("stop") -> speak("ঠিক আছে।")
            else -> speak("এই কমান্ডটি এখনো শেখানো হয়নি। অনলাইন AI সংযোগ পরবর্তী সংস্করণে যোগ হবে।")
        }
    }

    private fun openWeb(url: String, message: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            speak(message)
        } catch (_: Exception) { speak("লিংকটি খোলা যায়নি।") }
    }

    private fun confirmCall(number: String) {
        AlertDialog.Builder(this).setTitle("কল নিশ্চিত করুন")
            .setMessage("$number নম্বরে কল করব?")
            .setPositiveButton("হ্যাঁ, কল করুন") { _, _ ->
                if (checkSelfPermission(Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
                    pendingCall = number
                    requestPermissions(arrayOf(Manifest.permission.CALL_PHONE), 201)
                } else placeCall(number)
            }.setNegativeButton("বাতিল", null).show()
    }

    private fun placeCall(number: String) {
        try {
            startActivity(Intent(Intent.ACTION_CALL, Uri.parse("tel:$number")))
        } catch (_: SecurityException) { speak("কল করার অনুমতি পাওয়া যায়নি।") }
    }

    private fun confirmSms(number: String, message: String) {
        if (message.isBlank()) { speak("মেসেজ খালি রাখা যাবে না।"); return }
        pendingSmsNumber = number
        pendingSmsText = message
        speak("মেসেজটি হলো: $message")
        AlertDialog.Builder(this).setTitle("SMS পাঠানোর অনুমতি")
            .setMessage("$number নম্বরে এই মেসেজ পাঠাব?\n\n$message")
            .setPositiveButton("হ্যাঁ, পাঠান") { _, _ ->
                if (checkSelfPermission(Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(arrayOf(Manifest.permission.SEND_SMS), 202)
                } else sendSmsNow()
            }.setNegativeButton("বাতিল", null).show()
    }

    private fun sendSmsNow() {
        try {
            @Suppress("DEPRECATION")
            val sms = android.telephony.SmsManager.getDefault()
            sms.sendTextMessage(pendingSmsNumber, null, pendingSmsText, null, null)
            speak("SMS পাঠানোর অনুরোধ সম্পন্ন হয়েছে।")
        } catch (_: Exception) { speak("SMS পাঠানো যায়নি।") }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        val granted = grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED
        when (requestCode) {
            201 -> if (granted) pendingCall?.let { placeCall(it) } else speak("কলের অনুমতি দেওয়া হয়নি।")
            202 -> if (granted) sendSmsNow() else speak("SMS-এর অনুমতি দেওয়া হয়নি।")
        }
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
