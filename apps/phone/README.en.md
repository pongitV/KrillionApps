<div align="center">

<img src="../../assets/icons/phone.svg" alt="Krillion Phone" width="88" />

# Krillion Phone

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Offline silent-aware T9 dialer with Dual SIM, integrated **Contacts** tab (merged from Krillion Contacts), and smart call blocker with spam suggestions.

</div>

- **Package:** `com.krillion.phone`
- **Version:** `0.1.1.T`
- **Permissions:** `CALL_PHONE`, `READ_CALL_LOG`, `READ_CONTACTS`, `WRITE_CONTACTS`, and `READ_PHONE_STATE` (zero network access)
- **Backup / Export:** JSON backup of block rules and speed dial via SAF, plus contact notes synced to the `contacts` folder in **Krillion Notes**

## Features
- **Integrated Contacts (Samsung Phone-style):** replaces the old speed-dial tab with a full contacts list featuring pinned contacts on top, filters, a **`+`** button opening native `AddContactScreen`, multiple phone numbers, and **per-contact notes synced to Notes**.
- **Silent-Aware T9 Dialer & Dual SIM:** instant T9 or number filtering, respects device silent/mute volume (no keypad sound when muted), and Dual SIM selection.
- **Redesigned Blocker & Spam Suggestions:** clean layout supporting Exact, Wildcard (`+27*`), and Regex rules, automatic detection of frequently rejected numbers, and a **button opening a dedicated spam-suggestion screen**.
- **Call Log & Editable Filters:** dropdown rules (`missed`, `received`, `dialed`, `blocked`, `dur_min:>5`), customizable grid, and default-app selector in Settings.

## Ideal Benchmark & Roadmap
- **Benchmark:** Fossify Phone + Samsung Phone + Yet Another Call Blocker
- **Already matched:** silent-aware T9 dialer, Dual SIM, integrated Contacts (pinned, native `+`, Notes sync), redesigned blocker with auto-detected spam-suggestion screen, editable filters, and regex rules.
- **Next ideal milestones:** custom `InCallService` call UI, local recording (where supported), and VoIP/SIP accounts.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:phone:testDebugUnitTest :apps:phone:assembleDebug
adb install -r "apks\debug\krillion-phone-debug.apk"
```
