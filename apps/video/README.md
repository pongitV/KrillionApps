<div align="center">

<img src="../../assets/icons/video.svg" alt="Krillion Video" width="88" />

# Krillion Video

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Reprodutor de vídeo offline com gestos estilo mpv/Next Player, suporte a legendas `.srt`/`.vtt`/`.ass`, atraso de legenda e repetição A-B.

</div>

- **Pacote:** `com.krillion.video`
- **Versão:** `0.1.0`
- **Permissões:** `READ_MEDIA_VIDEO` (opcional com abertura via SAF; zero rede)
- **Backup / Exportação:** Posições de retomada, favoritos e preferências locais em JSON

## Recursos
- **Biblioteca e Filtros Editáveis:** listagem local por pastas, dropdown de filtros editáveis (`res:>=1080`, `dur_min:<2`, `dur_min:>15`, `state:in_progress`, `tag:fav`) e busca por FAB flutuante.
- **Player com Gestos:** arrasto vertical na esquerda para brilho, direita para volume, horizontal para avanço/recuo e toque duplo (`-10s` / `+10s`), além de bloqueio de tela e proporções de vídeo sem barras de rolagem horizontal.
- **Legendas e Controle Fino:** carregamento de `.srt`, `.vtt` e `.ass`/`.ssa` via SAF, ajuste de atraso em milissegundos, escala da fonte, velocidade (`0.5x` a `2.0x`) e loop A-B.

## Referência Ideal e Comparativo
- **Referência:** mpv-android + VLC + Nova Video Player
- **Já atendido:** gestos estilo mpv (brilho/volume/seek), legendas `.srt`/`.vtt`/`.ass` com ajuste de atraso e escala, velocidade de reprodução, loop A-B, modos de proporção, bloqueio de toque e filtros editáveis.
- **Próximos marcos ideais:** backend nativo FFmpeg/libmpv para decodificação HW/SW de MKV/HEVC/AV1/EAC3/DTS, Picture-in-Picture (PiP), troca de múltiplas faixas de áudio/legendas embutidas e streaming SMB/LAN.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:video:testDebugUnitTest :apps:video:assembleDebug
adb install -r "apks\debug\krillion-video-debug.apk"
```
