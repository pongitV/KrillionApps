<div align="center">

<img src="../../assets/icons/camera.svg" alt="Krillion Camera" width="88" />

# Krillion Camera

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Câmera privada offline via Camera2 sem permissão de localização, com remoção automática de EXIF/GPS e interface redesenhada para Foto e Vídeo.

</div>

- **Pacote:** `com.krillion.camera`
- **Versão:** `0.1.1.L`
- **Permissões:** `CAMERA` (solicitada explicitamente ao abrir) e `RECORD_AUDIO` opcional apenas para gravação de vídeo com microfone (zero rede, zero GPS)
- **Backup / Exportação:** Salvamento local direto em `Pictures/KrillionCamera` e `Movies/KrillionCamera`

## Recursos
- **Fluxo de Permissão e Privacidade:** solicitação clara da permissão de câmera ao iniciar, limpeza automática de metadados EXIF/GPS na captura JPEG e opção de gravar vídeo sem microfone.
- **Layout Redesenhado Foto / Vídeo:** alternância clara entre modos de Foto e Vídeo, botão de alternar grade, controles rápidos de zoom e modos de captura (gráfico de linhas/histograma removido do topo direito).
- **Presets Editáveis e Nível:** perfis rápidos customizáveis em dropdown (`Clean Auto`, `Pro Manual`, `Selfie 3s`, `Silent Video`), nível de horizonte por acelerômetro, obturador/foco manual e perfis de vídeo até 4K.

## Referência Ideal e Comparativo
- **Referência:** Open Camera + GrapheneOS Camera
- **Já atendido:** fluxo explícito de permissão Camera2, separação visual Foto/Vídeo, grade/modos/zoom diretos, remoção automática de EXIF/GPS, nível de horizonte, perfis até 4K e controles manuais.
- **Próximos marcos ideais:** captura RAW em DNG, focus peaking, scanner QR integrado e captura multi-frame HDR/noite.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:camera:testDebugUnitTest :apps:camera:assembleDebug
adb install -r "apks\debug\krillion-camera-debug.apk"
```
