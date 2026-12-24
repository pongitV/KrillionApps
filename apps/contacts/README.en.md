<div align="center">

<img src="../../assets/icons/contacts.svg" alt="Krillion Contacts" width="88" />

# Krillion Contacts

<p><a href="README.md">Português (Brasil)</a> | <strong>English (US)</strong></p>

Offline contacts manager with favorites, editable groups, duplicate merge, and vCard (`.vcf`) import/export.

</div>

> **Merged module (starting in `v0.1.1`):** contacts features were integrated directly into **[Krillion Phone](../phone/README.en.md)**. This module remains in the repository for historical reference only.

- **Package:** `com.krillion.contacts`
- **Version:** `0.1.0`
- **Permissions:** Optional `READ_CONTACTS` on demand only when importing system contacts
- **Backup / Export:** JSON backup and vCard `.vcf` (RFC 6350) files via SAF

## Features
- **Contacts & Birthdays:** floating search FAB (name, number, email, company, or group), upcoming birthdays card, and quick shortcuts for dialer, SMS, and email.
- **Editable Groups & Custom Fields:** create, edit, reorder, and delete groups in a dropdown bar, plus custom fields persisted in vCard (`X-KRILLION-*`).
- **vCard (`.vcf`), QR Code & Duplicates:** `.vcf` import/export via SAF, instant vCard QR sharing, duplicate merge, and optional Android contacts import.
- **Interoperability:** receives text via `ACTION_SEND` and shares contact cards in Markdown to **Notes**.

## Ideal Benchmark & Roadmap
- **Benchmark:** Fossify Contacts + Simple Contacts
- **Already matched:** favorites, editable groups/filters, custom fields, duplicate detection and merge, QR vCard sharing, and `.vcf` import/export.
- **Next ideal milestones:** CardDAV sync, contact photo cropping with Caller ID integration in **Krillion Phone**, birthday reminders synced to **Krillion Calendar**, and private encrypted contacts.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:contacts:testDebugUnitTest :apps:contacts:assembleDebug
adb install -r "apks\debug\krillion-contacts-debug.apk"
```
