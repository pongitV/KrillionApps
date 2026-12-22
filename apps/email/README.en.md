<div align="center">

<img src="../../assets/icons/email.svg" alt="Krillion Email" width="88" />

# Krillion Email

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Direct IMAP/SMTP mail client with tracking-pixel blocking, URL tracker stripping, and a merged folder/filter toolbar.

</div>

- **Package:** `com.krillion.email`
- **Version:** `0.1.0`
- **Permissions:** `INTERNET` (used on demand for direct IMAP/SMTP connections; zero telemetry)
- **Backup / Export:** Safe JSON backup via SAF (passwords automatically stripped) and text/Markdown sharing

## Features
- **Pure-Kotlin Direct IMAP/SMTP Client:** syncs mailboxes over TLS sockets (port 993) and sends via SMTPS (465) or STARTTLS (587), with dropdown presets for Fastmail, Posteo, Disroot, Gmail (App Password), and custom servers.
- **Local Privacy Shield:** detects and blocks remote images / 1x1 tracking pixels before rendering and strips parameters such as `utm_*`, `fbclid`, `gclid`, `mc_cid`, and `mc_eid` from URLs.
- **Merged Folder + Editable Filter Bar:** single row combining folder picker (`Inbox`/`Sent`/`Drafts`/`Archive`/`Trash`) and editable rules (`state:unread`, `tag:starred`, `has_attach:true`, `trackers:true`, `from:`, `account:`), plus floating search FAB.
- **Complete Local Flow:** local drafts, archive, trash, read/star flags, and password-redacted backup.

## Ideal Benchmark & Roadmap
- **Benchmark:** FairEmail + Thunderbird for Android (K-9 Mail)
- **Already matched:** direct IMAP/SMTP client, provider presets, merged folder/filter bar, tracking-pixel shield, URL tracker stripping, and editable filters.
- **Next ideal milestones:** IMAP IDLE background push and OAuth2/XOAUTH2, OpenPGP/Autocrypt end-to-end encryption, rich HTML composer with attachments and inline images, and unified multi-account inbox.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:email:testDebugUnitTest :apps:email:assembleDebug
adb install -r "apks\debug\krillion-email-debug.apk"
```
