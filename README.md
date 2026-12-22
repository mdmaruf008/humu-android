# HUMU (হুমু) — Android voice assistant starter

A Kotlin Android Studio starter for a Bangla/English voice assistant.

## Included in this first build
- Tap-to-talk speech recognition (Bangla `bn-BD` preference; depends on the phone's speech service).
- Text-to-speech response (Bangla voice when installed; otherwise English fallback).
- Local time and date commands.
- Opens Google and YouTube.
- Phone calls only after a confirmation dialog and Android permission.
- SMS text is shown/read aloud and sent only after a second explicit confirmation and Android permission.

## Not included yet
- Always-listening wake word / screen-off service.
- General-purpose control of every app or phone setting.
- Online generative AI backend, offline speech model, contacts lookup, WhatsApp, notifications, or accessibility automation.

Android deliberately restricts many actions. HUMU cannot safely or legitimately control literally everything. Each sensitive action must use Android permissions and user confirmation. Keep wake-word listening as an opt-in foreground service in a later version; do not secretly record audio.

## Build with Android Studio
1. Install Android Studio and Android SDK Platform 35.
2. Open this repository folder as an existing project.
3. Let Gradle sync. Use JDK 17.
4. Connect your Android phone, enable Developer options and USB debugging, then press Run.
5. To create an APK: **Build → Build Bundle(s) / APK(s) → Build APK(s)**. The debug APK is normally under `app/build/outputs/apk/debug/`.

## Example commands
- "এখন কয়টা বাজে?"
- "আজ কত তারিখ?"
- "ইউটিউব খোলো"
- "গুগল খোলো"
- কলের জন্য নম্বরের ঘরে নম্বর লিখে বলুন "কল করো"
- SMS-এর জন্য নম্বর লিখে বলুন "মেসেজ", তারপর মেসেজ লিখে নিশ্চিত করুন

This is a starter project, not a fully featured AI assistant. Test calls and SMS carefully on a secondary/test number first.
