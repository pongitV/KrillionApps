<div align="center">

<img src="../../assets/icons/messages.svg" alt="Krillion Messages" width="88" />

# Krillion Messages

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Private offline SMS manager with automatic OTP extraction, regex spam rules, and quick-reply templates.

</div>

- **Package:** `com.krillion.messages`
- **Version:** `0.1.0`
- **Permissions:** Optional `READ_SMS` on demand (no network access)
- **Backup / Export:** Rules and templates in JSON via SAF and plain-text thread sharing to **Notes**

## Features
- **Automatic OTP Extractor (EN / PT-BR):** detects 4 to 8 digit 2FA codes and displays a one-tap copy button on the thread card.
- **Offline Anti-Spam:** keyword or regular expression (regex) blocking with a real-time rule tester.
- **Editable Dropdown Filters:** create, rename, edit rules (`state:unread`, `otp:true`, `tag:pinned`, `has_link:true`, `state:spam`, `state:archived`, or keywords), reorder, and remove filters with floating search FAB.
- **Local Scheduling & Templates:** scheduled SMS reminders, custom quick replies, and pinned/archived conversations.

## Ideal Benchmark & Roadmap
- **Benchmark:** QUIK (QKSMS) + Fossify Messages
- **Already matched:** offline SMS inbox, automatic OTP code extractor, regex anti-spam rules, scheduled messages, quick templates, pin/archive, and editable filters.
- **Next ideal milestones:** full MMS media attachments and group messaging, default SMS handler write/delete support, encrypted SMS/RCS bridge, and automatic cleanup of old OTPs after 24h.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:messages:testDebugUnitTest :apps:messages:assembleDebug
adb install -r "apks\debug\krillion-messages-debug.apk"
```
