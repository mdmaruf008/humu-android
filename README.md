# HUMU (হুমু) — Bangla-first Android Assistant

HUMU is a permission-based Android assistant prototype with Bangla/English speech input and Bangla text-to-speech.

## Current capabilities
- Tap-to-talk speech recognition using the Android speech service (Bangla preference).
- Type a command as an alternative to speaking.
- Bangla spoken responses and local time/date.
- Launch installed YouTube, WhatsApp, Facebook, Messenger and Gmail apps.
- Open camera, Google Maps, web search and Android Settings.
- Open Wi-Fi and Bluetooth settings panels (the user completes any toggle).
- Turn the flashlight on/off after camera permission.
- Open the alarm setup screen.
- Place a phone call only after an explicit confirmation and Android permission.
- Send SMS only after the user writes the message, confirms it, and grants Android permission.

## Example commands
- "এখন কয়টা বাজে?" / "আজ কত তারিখ?"
- "ইউটিউব খোলো", "হোয়াটসঅ্যাপ খোলো", "ফেসবুক খোলো", "জিমেইল খোলো"
- "ক্যামেরা খোলো", "গুগল ম্যাপ খোলো", "সেটিংস খোলো"
- "ওয়াইফাই সেটিংস", "ব্লুটুথ সেটিংস"
- "ফ্ল্যাশলাইট জ্বালাও", "ফ্ল্যাশলাইট বন্ধ করো"
- "অ্যালার্ম সেট করো"
- Enter a phone number, then say "কল করো" or "মেসেজ পাঠাও".

## Important limitations
This build is a useful command-based assistant, not yet a general-purpose AI agent. It does not yet have an online AI backend, an on-device offline language model, contact-name resolution, WhatsApp message automation, notification reading, or an always-on "Hey HUMU" wake-word service. Those features need additional components, testing, and in some cases Android special permissions or a secure backend. Android does not allow an ordinary app to control every phone function silently. Wi-Fi/Bluetooth commands open Android's own settings panels; the user confirms changes there.

Wake-word listening must be opt-in, visible, and implemented as a microphone foreground service subject to Android background and battery restrictions. Do not use hidden recording. Calls and SMS remain confirmation-gated.

## Build
Open the repository in Android Studio with JDK 17 and Android SDK 35, or use the GitHub Actions workflow to build a debug APK.
