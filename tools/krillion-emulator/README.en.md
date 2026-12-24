<div align="center">
  <h1>Krillion Emulator Lab</h1>
  <p><strong>Educational Android emulator test bench for running and inspecting all 20 Krillion apps on your PC.</strong></p>
  <p><a href="README.md">Versão em Português (Brasil)</a></p>
</div>

---

## How an Android Emulator Works

- **QEMU + `emulator.exe`**: virtualizes CPU (`x86_64`), RAM, display, and GPU to boot a real Android 16 (`android-36`) system image.
- **AVD (`krillion_api36`)**: hardware profile stored under `~/.android/avd/krillion_api36.avd/config.ini` (RAM, heap, GPU mode, and keyboard forwarding).
- **ADB (`adb.exe`)**: bridge between your PC and the running Android instance to install APKs, launch apps, toggle system themes, and inspect logs.
- **Underlying Commands**:
  - `adb install -r <apk>`: installs or upgrades an APK while keeping app data.
  - `adb shell monkey -p <package> -c android.intent.category.LAUNCHER 1`: launches the app's main launcher activity.
  - `adb shell cmd uimode night yes|no`: switches between dark and light system mode.
  - `adb exec-out screencap -p`: captures the current display as a PNG.
  - `adb logcat`: reads runtime logs and crash traces (`FATAL EXCEPTION`).
  - `adb shell dumpsys media.audio_flinger`: prints sample rate, PCM format, and active audio tracks.

## Quick Start

### Option 1: Desktop GUI
Double-click [`open-gui.bat`](open-gui.bat) or run:

```powershell
pwsh -STA -ExecutionPolicy Bypass -File .\tools\krillion-emulator\krillion-emu-gui.ps1
```

The WPF desktop window includes emulator controls (Start, Cold Boot, Stop, Dark/Light Theme, Screenshot, Audio Audit), a vertical list of all 20 apps with APK status, an **AVD Configuration** tab (RAM, VM Heap, CPU cores, GPU mode, keyboard, Fast Boot, audio output), and a live log console.

### Option 2: Interactive Menu (terminal)
Double-click [`start-emulator.bat`](start-emulator.bat) or run:

```powershell
.\tools\krillion-emulator\krillion-emu.ps1
```

### Option 3: Direct Commands

```powershell
# 1. Create and tune the AVD using the installed android-36 image
.\tools\krillion-emulator\krillion-emu.ps1 -Action setup

# 2. Boot the emulator
.\tools\krillion-emulator\krillion-emu.ps1 -Action start

# 3. Install all 20 APKs (or a single app such as -App music)
.\tools\krillion-emulator\krillion-emu.ps1 -Action install -App all

# 4. Launch an app and save a screenshot
.\tools\krillion-emulator\krillion-emu.ps1 -Action launch -App music
.\tools\krillion-emulator\krillion-emu.ps1 -Action screenshot -App music

# 5. Switch dark / light theme
.\tools\krillion-emulator\krillion-emu.ps1 -Action theme -Theme light

# 6. Run automated smoke test (install, launch, crash check, screenshot)
.\tools\krillion-emulator\krillion-emu.ps1 -Action smoke -App music

# 7. Audit audio pipeline (Krillion Music)
.\tools\krillion-emulator\krillion-emu.ps1 -Action audio-audit

# 8. Shut down the emulator
.\tools\krillion-emulator\krillion-emu.ps1 -Action stop
```

Screenshots are saved to `tools/krillion-emulator/screenshots/` (git-ignored).
