<div align="center">

<img src="../../assets/icons/messages.svg" alt="Krillion Messages" width="88" />

# Krillion Messages

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Private offline SMS manager with bottom tabs, full-screen thread and compose views with contacts picker, OTP extractor, and regex anti-spam.

</div>

- **Package:** `com.krillion.messages`
- **Version:** `0.1.1.O`
- **Permissions:** `READ_SMS`, `SEND_SMS`, `RECEIVE_SMS`, and `READ_CONTACTS` (zero network access)
- **Backup / Export:** Rules and templates in JSON via SAF and conversation sharing to **Notes**

## Features
- **Bottom Tabs & Full-Screen Views:** bottom `NavigationBar` navigation; tapping a thread or composing opens a dedicated full-screen view with contacts picker instead of popups.
- **Highlighted OTPs & Cleanup:** automatic 2FA code extractor (EN / PT-BR) with quick copy button, **theme-colored border** around OTP messages, and 1-tap cleanup of OTPs older than 24h.
- **Quick Replies & Thread Controls:** quick replies collected under a single menu button, delete icon with confirmation next to pin, archive/pin controls, and customizable grid.
- **Anti-Spam & Scheduling:** keyword/regex spam rules with live tester and local scheduled send reminders.

## Ideal Benchmark & Roadmap
- **Benchmark:** QUIK (QKSMS) + Fossify Messages
- **Already matched:** bottom tabs, full-screen thread/compose with contacts, quick-replies menu, theme-bordered OTPs with > 24h cleanup, regex anti-spam, delete confirmation, and scheduling.
- **Next ideal milestones:** full MMS/group messaging support, complete default SMS handler role, and encrypted messaging bridge.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:messages:testDebugUnitTest :apps:messages:assembleDebug
adb install -r "apks\debug\krillion-messages-debug.apk"
```
