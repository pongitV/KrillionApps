<div align="center">

<img src="../../assets/icons/email.svg" alt="Krillion Email" width="88" />

# Krillion Email

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Direct IMAP/SMTP client inspired by K-9 Mail / Thunderbird with bottom navigation tabs, unified multi-account inbox, and privacy shield.

</div>

- **Package:** `com.krillion.email`
- **Version:** `0.1.1.U`
- **Permissions:** `INTERNET` (used strictly on demand for direct IMAP/SMTP connections; zero telemetry)
- **Backup / Export:** Safe JSON backup via SAF (passwords stripped automatically) and text/Markdown share

## Features
- **Bottom Navigation Tabs:** ergonomic `NavigationBar` tabs anchored at the bottom of the screen.
- **Multi-Provider Direct IMAP/SMTP:** syncs mailboxes over TLS (port 993) and sends via SMTPS (465) or STARTTLS (587), with K-9 Mail-inspired presets for Fastmail, Posteo, Disroot, Gmail (App Password), and custom servers.
- **Local Privacy Shield:** blocks remote images / 1x1 tracking pixels before rendering, shows MIME attachment badges, and strips `utm_*`, `fbclid`, `gclid`, `mc_cid`, and `mc_eid` tracking parameters from URLs.
- **Unified Inbox & Editable Filters:** folder selector (`Inbox`/`Sent`/`Drafts`/`Archive`/`Trash`), customizable filter rules (`state:unread`, `tag:starred`, `has_attach:true`, `trackers:true`, `from:`, `account:`), floating search, and editable grid.

## Ideal Benchmark & Roadmap
- **Benchmark:** FairEmail + Thunderbird for Android (K-9 Mail)
- **Already matched:** bottom tabs, direct multi-provider IMAP/SMTP, unified inbox, MIME badges, tracking-pixel shield, URL tracker stripping, and editable filters.
- **Next ideal milestones:** IMAP IDLE push and OAuth2/XOAUTH2, end-to-end OpenPGP/Autocrypt encryption, and rich HTML composer.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:email:testDebugUnitTest :apps:email:assembleDebug
adb install -r "apks\debug\krillion-email-debug.apk"
```
