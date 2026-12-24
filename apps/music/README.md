<div align="center">

<img src="../../assets/icons/music.svg" alt="Krillion Music" width="88" />

# Krillion Music

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Reprodutor de música local com motor **Hi-Res Float32**, **USB DAC Bit-Perfect (Android 14+)**, espectrograma animado de onda com camarões, letras LRCLIB ao deslizar na capa e DSP em seções.

</div>

- **Pacote:** `com.krillion.music`
- **Versão:** `0.1.1.C`
- **Permissões:** `READ_MEDIA_AUDIO`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `POST_NOTIFICATIONS` e `INTERNET` (somente sob demanda para letras no LRCLIB e tags/capas no MusicBrainz / Cover Art Archive; zero telemetria)
- **Backup / Exportação:** Backup JSON de posições, letras e ajustes de DSP via SAF

## Recursos
- **Áudio Audiófilo por Padrão (Hi-Res Float32 / FLAC):** reprodução limpa de FLAC e arquivos Hi-Res já configurada com melhor qualidade por padrão, pipeline `PCM_FLOAT`, USB DAC bit-perfect (API 34+), UAC/DSD/DoP (NDK), gapless, `MediaSession` e **true shuffle**.
- **Player Minimalista, Letras e Espectrograma:** capa centralizada em fundo preto puro com controles quadrados arredondados, **espectrograma em onda azul com camarões**, **letras sincronizadas estilo Spotify ao deslizar a capa** (busca automática no LRCLIB) e linhas completas para **A-B Loop** (acima da velocidade), velocidade e sleep timer customizável.
- **Biblioteca Direta e Busca Completa:** navegação direta por toda a biblioteca (aba Queue removida), busca por música, artista ou álbum, capas grandes até as bordas com artista acima do álbum, formato, tamanho, qualidade e duração.
- **DSP em Seções e Auto-Tag com Preview:** Equalizadores no topo (10 bandas + AutoEQ), **ReplayGain universal, por faixa ou por album** em faixa própria (legacy bass boost removido), pré-amp/balanço lado a lado, e aba de Tags com preview **antes e depois** (incluindo comparação de capas).

## Referência Ideal e Comparativo
- **Referência:** Neutron / USB Audio Player PRO + Poweramp + MusicBrainz Picard
- **Já atendido:** Hi-Res Float32/FLAC limpo por padrão, USB DAC bit-perfect, UAC/DSD/DoP (NDK), espectrograma camarões, letras LRCLIB ao deslizar, Auto-Tag com preview antes/depois, DSP em seções com ReplayGain completo, true shuffle e busca unificada.
- **Próximos marcos ideais:** decodificação de APE/WavPack/TTA (FFmpeg) e escrita in-place universal de tags.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:music:testDebugUnitTest :apps:music:assembleDebug
adb install -r "apks\debug\krillion-music-debug.apk"
```
