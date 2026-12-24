<div align="center">

<img src="../../assets/icons/video.svg" alt="Krillion Video" width="88" />

# Krillion Video

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Reprodutor de vídeo offline com motor **Media3 ExoPlayer**, Picture-in-Picture, loop A-B detalhado e **Editor de Vídeo** estilo KineMaster integrado.

</div>

- **Pacote:** `com.krillion.video`
- **Versão:** `0.1.1.G`
- **Permissões:** `READ_MEDIA_VIDEO` (opcional com abertura via SAF; zero rede)
- **Backup / Exportação:** Posições de retomada, favoritos e preferências locais em JSON; vídeos editados exportados via Media3 Transformer

## Recursos
- **Motor Media3 ExoPlayer e PiP:** reprodução estável sem crashes, suporte a Picture-in-Picture (PiP), velocidade ajustável e controles limpos (**gestos de brilho/volume removidos**, assim como botões de ajuste visual e legenda sobrepostos).
- **Loop A-B Horizontal Expandido:** marcação precisa e visual mais ampla para trechos repetidos.
- **Editor de Vídeo Estilo KineMaster:** corte (split) de trechos, **arrastar e soltar / reordenação rápida de clipes**, ajustes e exportação local usando Media3 Transformer.
- **Biblioteca Alinhada ao Music:** cards com o mesmo layout atualizado do Krillion Music, grade customizável, filtros editáveis e busca por FAB flutuante.

## Referência Ideal e Comparativo
- **Referência:** mpv-android + VLC + KineMaster
- **Já atendido:** Media3 ExoPlayer estável, biblioteca atualizada, PiP, loop A-B horizontal expandido e Editor de Vídeo com corte, reordenação drag-and-drop e exportação.
- **Próximos marcos ideais:** backend libmpv/FFmpeg para formatos legados (DTS/AV1), múltiplas faixas embutidas e streaming SMB/LAN.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:video:testDebugUnitTest :apps:video:assembleDebug
adb install -r "apks\debug\krillion-video-debug.apk"
```
