<div align="center">

<img src="../../assets/icons/phone.svg" alt="Krillion Phone" width="88" />

# Krillion Phone

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Offline dialer with T9 search, Dual SIM support, speed dial (`1-9`), and wildcard/regex call blocking.

</div>

- **Package:** `com.krillion.phone`
- **Version:** `0.1.0`
- **Permissions:** Optional `CALL_PHONE`, `READ_CALL_LOG`, `READ_CONTACTS`, `READ_PHONE_STATE` on demand (no network access)
- **Backup / Export:** JSON backup for block rules and speed dial via SAF

## Features
- **T9 Keypad & Dual SIM:** instant contact filtering by T9 digits or phone number, DTMF tones, SIM selector, and long-press speed dial (`1-9`).
- **Call Log & Editable Filters:** dropdown rules (`missed`, `received`, `outgoing`, `blocked`, `dur_min:>5`) or custom user filters.
- **Call Blocker:** local blocking of unknown callers and Exact, Wildcard (`+27*`), or Regex rules with a real-time number tester.

## Ideal Benchmark & Roadmap
- **Benchmark:** Fossify Phone + Yet Another Call Blocker
- **Already matched:** offline T9 dialer, Dual SIM selection, speed dial, editable call-log filters, and regex call blocker.
- **Next ideal milestones:** full `InCallService` custom call UI, local call recording (where OS permits), offline community spam database import, and VoIP/SIP account support.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:phone:testDebugUnitTest :apps:phone:assembleDebug
adb install -r "apks\debug\krillion-phone-debug.apk"
```
