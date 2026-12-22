<div align="center">

<img src="../../assets/icons/camera.svg" alt="Krillion Camera" width="88" />

# Krillion Camera

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Câmera privada offline via Camera2 sem permissão de localização, com remoção automática de EXIF/GPS e controles compactos.

</div>

- **Pacote:** `com.krillion.camera`
- **Versão:** `0.1.0`
- **Permissões:** `CAMERA` e `RECORD_AUDIO` opcional apenas para gravação de vídeo com microfone (zero rede, zero GPS)
- **Backup / Exportação:** Salvamento local direto em `Pictures/KrillionCamera` e `Movies/KrillionCamera`

## Recursos
- **Privacidade por Padrão:** limpeza automática de metadados EXIF na captura JPEG e opção de gravar vídeo sem microfone.
- **Presets Editáveis:** crie, edite, reordene ou apague perfis rápidos (`Clean Auto`, `Pro Manual`, `Selfie 3s`, `Silent Video`) em dropdown.
- **Visor Avançado e Controles Compactos:** histograma de luminância ao vivo, nível de horizonte por acelerômetro, compensação EV via **stepper numérico (`-6..+6`)** e 2 linhas compactas de dropdowns para `ISO`, `Grid`, `WB`, `Timer`, `Burst` e `Zoom`.

## Referência Ideal e Comparativo
- **Referência:** Open Camera + GrapheneOS Camera
- **Já atendido:** preview Camera2 ao vivo, remoção automática de EXIF/GPS, presets editáveis, histograma ao vivo, nível de horizonte, EV por stepper numérico, dropdowns compactos (`ISO`/`Grid`/`WB`/`Timer`/`Burst`/`Zoom`) e foto/vídeo.
- **Próximos marcos ideais:** captura RAW em DNG, velocidade de obturador manual e foco manual com focus peaking, modo scanner de QR/código de barras e captura multi-frame HDR/noite com perfis de bitrate/FPS.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:camera:testDebugUnitTest :apps:camera:assembleDebug
adb install -r "apks\debug\krillion-camera-debug.apk"
```
