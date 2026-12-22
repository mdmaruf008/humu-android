package com.humu.assistant

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.Settings
import android.speech.RecognizerIntent
import android.speech.RecognitionListener
import android.speech.SpeechRecognizer
import android.os.Bundle as AndroidBundle
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var listening = false
    private var pendingCall: String? = null
    private var pendingSmsNumber: String? = null
    private var pendingSmsText: String? = null
    private var torchOn = false
    private lateinit var status: TextView
    private lateinit var commandInput: EditText
    private lateinit var numberInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        buildUi()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 24)
        }
        val heading = TextView(this).apply {
            text = "H U M U\nহুমু"
            textSize = 30f
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 12)
        }
        status = TextView(this).apply {
            text = "আমি প্রস্তুত। মাইক্রোফোন চাপুন অথবা নির্দেশ লিখুন।"
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(8, 18, 8, 18)
        }
        commandInput = EditText(this).apply {
            hint = "যেমন: ইউটিউব খোলো / ফ্ল্যাশলাইট জ্বালাও"
            setSingleLine(false)
        }
        numberInput = EditText(this).apply {
            hint = "কল বা SMS-এর নম্বর (প্রয়োজনে)"
            inputType = 3
        }
        val mic = Button(this).apply {
            text = "🎙 বাংলায় কথা বলুন"
            setOnClickListener { listen() }
        }
        val run = Button(this).apply {
            text = "নির্দেশ চালাও"
            setOnClickListener { handleCommand(commandInput.text.toString().trim()) }
        }
        val help = Button(this).apply {
            text = "কী কী বলতে পারি?"
            setOnClickListener { showHelp() }
        }
        root.addView(heading)
        root.addView(status)
        root.addView(commandInput)
        root.addView(run)
        root.addView(mic)
        root.addView(numberInput)
        root.addView(help)
        val scroll = ScrollView(this).apply { addView(root) }
        setContentView(scroll)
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
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 200)
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            speak("এই ফোনে কোনো Speech Recognition service পাওয়া যাচ্ছে না। Google app বা Speech Services by Google ইনস্টল/আপডেট করে আবার চেষ্টা করুন।")
            return
        }
        try {
            speechRecognizer?.destroy()
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
            speechRecognizer?.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    status.text = "শুনছি... এখন বাংলায় নির্দেশ দিন।"
                }
                override fun onBeginningOfSpeech() { status.text = "আপনার কথা শুনছি..." }
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { status.text = "কথা শনাক্ত করছি..." }
                override fun onError(error: Int) {
                    listening = false
                    val message = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "মাইক্রোফোনে সমস্যা হয়েছে। অন্য অ্যাপ মাইক্রোফোন ব্যবহার করছে কি না দেখুন।"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "মাইক্রোফোনের অনুমতি পাওয়া যায়নি।"
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "ইন্টারনেট সংযোগে সমস্যা। ইন্টারনেট চালু করে আবার বলুন।"
                        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "কথা বুঝতে পারিনি। একটু কাছে থেকে স্পষ্ট করে আবার বলুন।"
                        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED, SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> "এই ফোনের Speech Recognition-এ বাংলা ভাষা সমর্থিত/ডাউনলোড করা নেই। Google Speech Services-এ বাংলা ভাষা যোগ করুন।"
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "ভয়েস সিস্টেম ব্যস্ত। কয়েক সেকেন্ড পরে আবার চেষ্টা করুন।"
                        else -> "ভয়েস শনাক্ত করা যায়নি (Error $error)। Google Speech Services আপডেট করে আবার চেষ্টা করুন।"
                    }
                    speak(message)
                }
                override fun onResults(results: Bundle?) {
                    listening = false
                    val heard = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    if (heard.isBlank()) {
                        speak("কোনো কথা শনাক্ত হয়নি। আবার মাইক্রোফোন চাপুন।")
                    } else {
                        commandInput.setText(heard)
                        handleCommand(heard)
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "bn-BD")
                putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            }
            listening = true
            speechRecognizer?.startListening(intent)
        } catch (_: Exception) {
            listening = false
            speak("ভয়েস ইনপুট চালু করা যায়নি। ফোনের Google Speech Services পরীক্ষা করুন।")
        }
    }

    private fun normalize(value: String): String =
        value.lowercase(Locale.ROOT).replace("৷", "").replace("।", "").trim()

    private fun handleCommand(raw: String) {
        val command = normalize(raw)
        if (command.isBlank()) { speak("আপনার নির্দেশটি শুনতে বা বুঝতে পারিনি।"); return }
        when {
            hasAny(command, "সময়", "কয়টা বাজে", "time") -> {
                val value = SimpleDateFormat("hh:mm a", Locale("bn", "BD")).format(Date())
                speak("এখন সময় $value")
            }
            hasAny(command, "তারিখ", "date", "আজ কত") -> {
                val value = SimpleDateFormat("dd MMMM yyyy", Locale("bn", "BD")).format(Date())
                speak("আজকের তারিখ $value")
            }
            hasAny(command, "ফ্ল্যাশলাইট বন্ধ", "টর্চ বন্ধ", "torch off", "flashlight off") -> setTorch(false)
            hasAny(command, "ফ্ল্যাশলাইট", "টর্চ", "torch on", "flashlight on") -> setTorch(true)
            hasAny(command, "ইউটিউব", "youtube") -> launchApp("com.google.android.youtube", "ইউটিউব")
            hasAny(command, "হোয়াটসঅ্যাপ", "হোয়াটসঅ্যাপ", "whatsapp") -> launchApp("com.whatsapp", "হোয়াটসঅ্যাপ")
            hasAny(command, "ফেসবুক", "facebook") -> launchApp("com.facebook.katana", "ফেসবুক")
            hasAny(command, "মেসেঞ্জার", "messenger") -> launchApp("com.facebook.orca", "মেসেঞ্জার")
            hasAny(command, "জিমেইল", "gmail") -> launchApp("com.google.android.gm", "জিমেইল")
            hasAny(command, "ক্যামেরা", "camera") -> openIntent(Intent("android.media.action.IMAGE_CAPTURE"), "ক্যামেরা")
            hasAny(command, "গুগল ম্যাপ", "ম্যাপ", "maps") -> openWeb("https://maps.google.com", "গুগল ম্যাপ খুলছি।")
            hasAny(command, "গুগল খোলো", "সার্চ", "search") -> {
                val query = raw.replace(Regex("(?i)google|গুগল|সার্চ|search|খোলো|করো"), "").trim()
                val q = if (query.isBlank()) "https://www.google.com" else "https://www.google.com/search?q=" + Uri.encode(query)
                openWeb(q, "গুগলে খুঁজছি।")
            }
            hasAny(command, "ব্রাউজার", "ইন্টারনেট", "browser") -> openWeb("https://www.google.com", "ব্রাউজার খুলছি।")
            hasAny(command, "ওয়াইফাই", "ওয়াইফাই", "wifi", "wi-fi") -> openSettings(Settings.Panel.ACTION_WIFI, "ওয়াই-ফাই সেটিংস খুলছি।")
            hasAny(command, "ব্লুটুথ", "bluetooth") -> openSettings(Settings.Panel.ACTION_BLUETOOTH, "ব্লুটুথ সেটিংস খুলছি।")
            hasAny(command, "সেটিংস", "settings") -> openSettings(Settings.ACTION_SETTINGS, "সেটিংস খুলছি।")
            hasAny(command, "অ্যালার্ম", "alarm", "ঘুম থেকে") -> setAlarm()
            hasAny(command, "কল", "ফোন করো", "call") -> {
                val number = numberInput.text.toString().trim()
                if (number.isBlank()) speak("নম্বরের ঘরে ফোন নম্বর লিখুন।") else confirmCall(number)
            }
            hasAny(command, "এসএমএস", "মেসেজ পাঠাও", "sms", "send message") -> {
                val number = numberInput.text.toString().trim()
                if (number.isBlank()) speak("SMS পাঠাতে নম্বরের ঘরে ফোন নম্বর লিখুন।")
                else {
                    val messageBox = EditText(this).apply { hint = "যে মেসেজ পাঠাবেন লিখুন" }
                    AlertDialog.Builder(this).setTitle("SMS লিখুন").setView(messageBox)
                        .setPositiveButton("পরবর্তী") { _, _ -> confirmSms(number, messageBox.text.toString()) }
                        .setNegativeButton("বাতিল", null).show()
                }
            }
            hasAny(command, "ডায়ালার", "ডায়াল প্যাড", "dialer") -> openIntent(Intent(Intent.ACTION_DIAL), "ফোন ডায়ালার খুলছি।")
            hasAny(command, "বন্ধ", "stop", "থামো") -> speak("ঠিক আছে।")
            else -> speak("এই নির্দেশটি এখনো সমর্থিত নয়। চাইলে গুগলে খুঁজে দিতে পারি—কমান্ডে সার্চ বলুন।")
        }
    }

    private fun hasAny(command: String, vararg terms: String) = terms.any { command.contains(it) }

    private fun launchApp(packageName: String, label: String) {
        val launch = packageManager.getLaunchIntentForPackage(packageName)
        if (launch != null) openIntent(launch, "$label খুলছি।")
        else speak("$label অ্যাপটি এই ফোনে ইনস্টল করা নেই।")
    }

    private fun openIntent(intent: Intent, message: String) {
        try { startActivity(intent); speak(message) }
        catch (_: Exception) { speak("এই কাজটি করা যায়নি বা প্রয়োজনীয় অ্যাপ পাওয়া যায়নি।") }
    }

    private fun openWeb(url: String, message: String) =
        openIntent(Intent(Intent.ACTION_VIEW, Uri.parse(url)), message)

    private fun openSettings(action: String, message: String) = openIntent(Intent(action), message)

    private fun setAlarm() {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_MESSAGE, "HUMU Alarm")
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        openIntent(intent, "অ্যালার্ম সেট করার স্ক্রিন খুলছি। সময়টি নিশ্চিত করুন।")
    }

    private fun setTorch(enabled: Boolean) {
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.CAMERA), 203)
            return
        }
        try {
            val manager = getSystemService(CAMERA_SERVICE) as CameraManager
            val cameraId = manager.cameraIdList.firstOrNull {
                manager.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            if (cameraId == null) { speak("এই ফোনে ফ্ল্যাশলাইট পাওয়া যায়নি।"); return }
            manager.setTorchMode(cameraId, enabled)
            torchOn = enabled
            speak(if (enabled) "ফ্ল্যাশলাইট জ্বালিয়েছি।" else "ফ্ল্যাশলাইট বন্ধ করেছি।")
        } catch (_: Exception) { speak("ফ্ল্যাশলাইট নিয়ন্ত্রণ করা যায়নি।") }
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
        try { startActivity(Intent(Intent.ACTION_CALL, Uri.parse("tel:$number"))) }
        catch (_: Exception) { speak("কল করা যায়নি।") }
    }

    private fun confirmSms(number: String, message: String) {
        if (message.isBlank()) { speak("মেসেজ খালি রাখা যাবে না।"); return }
        pendingSmsNumber = number
        pendingSmsText = message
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
            speak("SMS পাঠানোর অনুরোধ পাঠানো হয়েছে।")
        } catch (_: Exception) { speak("SMS পাঠানো যায়নি।") }
    }

    private fun showHelp() {
        val help = """সময় ও তারিখ: এখন কয়টা বাজে, আজ কত তারিখ
অ্যাপ: ইউটিউব খোলো, ফেসবুক খোলো, হোয়াটসঅ্যাপ খোলো, জিমেইল খোলো
ফোন: ক্যামেরা খোলো, গুগল ম্যাপ খোলো, সেটিংস খোলো
কানেকশন: ওয়াইফাই সেটিংস, ব্লুটুথ সেটিংস
টুল: ফ্ল্যাশলাইট জ্বালাও, ফ্ল্যাশলাইট বন্ধ করো, অ্যালার্ম সেট করো
কল/SMS: নম্বর লিখে কল করো / মেসেজ পাঠাও"""
        AlertDialog.Builder(this).setTitle("HUMU কমান্ড").setMessage(help)
            .setPositiveButton("ঠিক আছে", null).show()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        val granted = grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED
        when (requestCode) {
            200 -> if (granted) listen() else speak("মাইক্রোফোনের অনুমতি ছাড়া ভয়েস কমান্ড নেওয়া যাবে না।")
            201 -> if (granted) pendingCall?.let { placeCall(it) } else speak("কলের অনুমতি দেওয়া হয়নি।")
            202 -> if (granted) sendSmsNow() else speak("SMS-এর অনুমতি দেওয়া হয়নি।")
            203 -> if (granted) setTorch(true) else speak("ফ্ল্যাশলাইটের জন্য ক্যামেরা অনুমতি প্রয়োজন।")
        }
    }

    override fun onDestroy() {
        speechRecognizer?.cancel()
        speechRecognizer?.destroy()
        speechRecognizer = null
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
