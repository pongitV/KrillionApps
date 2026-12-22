<div align="center">
  <h1>Krillion Emulator Lab</h1>
  <p><strong>Bancada de emulação e aprendizado Android para testar todos os 19 apps Krillion direto no PC.</strong></p>
  <p><a href="README.en.md">English version</a></p>
</div>

---

## Como funciona um emulador Android (resumo didático)

- **QEMU + `emulator.exe`**: virtualiza CPU (`x86_64`), memória RAM, tela e GPU para rodar uma imagem real do Android 16 (`android-36`).
- **AVD (`krillion_api36`)**: perfil de hardware salvo em `~/.android/avd/krillion_api36.avd/config.ini` (RAM, heap, GPU e teclado físico).
- **ADB (`adb.exe`)**: ponte de comunicação entre o PC e o Android emulado. Permite instalar APKs, abrir apps, mudar o tema do sistema e inspecionar logs.
- **Comandos usados por baixo dos panos**:
  - `adb install -r <apk>`: instala ou atualiza um app mantendo dados.
  - `adb shell monkey -p <pacote> -c android.intent.category.LAUNCHER 1`: abre a tela inicial do app.
  - `adb shell cmd uimode night yes|no`: alterna entre tema escuro AMOLED e claro.
  - `adb exec-out screencap -p`: captura a tela atual em PNG.
  - `adb logcat`: lê logs e exceções (`FATAL EXCEPTION`) em tempo real.
  - `adb shell dumpsys media.audio_flinger`: mostra taxa de amostragem, formato PCM e trilhas ativas de áudio.

## Uso rápido

### Opção 1: Interface Gráfica (GUI)
Dê um duplo clique em [`open-gui.bat`](open-gui.bat) ou execute:

```powershell
pwsh -STA -ExecutionPolicy Bypass -File .\tools\krillion-emulator\krillion-emu-gui.ps1
```

A janela WPF inclui controle do emulador (Iniciar, Cold Boot, Desligar, Tema Escuro/Claro, Screenshot, Auditar Áudio), lista dos 19 apps com status do APK, aba de **Configuração AVD** (RAM, VM Heap, CPU, GPU, teclado, Fast Boot e áudio) e console de logs ao vivo.

### Opção 2: Menu interativo (terminal)
Dê um duplo clique em [`start-emulator.bat`](start-emulator.bat) ou execute:

```powershell
.\tools\krillion-emulator\krillion-emu.ps1
```

### Opção 3: Comandos diretos

```powershell
# 1. Criar e otimizar o AVD (ja usando a imagem android-36 instalada)
.\tools\krillion-emulator\krillion-emu.ps1 -Action setup

# 2. Iniciar o emulador
.\tools\krillion-emulator\krillion-emu.ps1 -Action start

# 3. Instalar todos os 19 APKs (ou um especifico com -App music)
.\tools\krillion-emulator\krillion-emu.ps1 -Action install -App all

# 4. Abrir um app e capturar screenshot
.\tools\krillion-emulator\krillion-emu.ps1 -Action launch -App music
.\tools\krillion-emulator\krillion-emu.ps1 -Action screenshot -App music

# 5. Alternar tema escuro / claro
.\tools\krillion-emulator\krillion-emu.ps1 -Action theme -Theme light

# 6. Smoke test automatico (instala, abre, checa crashes e salva screenshots)
.\tools\krillion-emulator\krillion-emu.ps1 -Action smoke -App music

# 7. Auditar pipeline de audio (Krillion Music)
.\tools\krillion-emulator\krillion-emu.ps1 -Action audio-audit

# 8. Encerrar emulador
.\tools\krillion-emulator\krillion-emu.ps1 -Action stop
```

As capturas de tela são salvas em `tools/krillion-emulator/screenshots/` (ignoradas pelo Git).
