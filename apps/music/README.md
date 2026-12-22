<div align="center">

<img src="../../assets/icons/music.svg" alt="Krillion Music" width="88" />

# Krillion Music

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Reprodutor de música local com motor **Hi-Res Float32**, suporte a **USB DAC Bit-Perfect (Android 14+)**, DSP paramétrico compacto de 10 bandas, ReplayGain, múltiplas filas, repetição A-B e letras `.lrc` sincronizadas.

</div>

- **Pacote:** `com.krillion.music`
- **Versão:** `0.1.0`
- **Permissões:** `READ_MEDIA_AUDIO` (opcional com abertura direta via SAF) e `INTERNET` (usada apenas sob toque explícito do usuário para buscar letras no LRCLIB e tags/capas no MusicBrainz / Cover Art Archive; zero telemetria)
- **Backup / Exportação:** Backup JSON de filas, posições, letras e ajustes de DSP via SAF

## Recursos
- **Motor Hi-Res Float32 e Bit-Perfect:** pipeline `MediaExtractor` + `MediaCodec` + `AudioTrack` em `PCM_FLOAT` na taxa nativa, com passthrough bruto `MIXER_BEHAVIOR_BIT_PERFECT` (no encoding exato negociado pelo DAC USB no Android 14+) e fallback transparente para `MediaPlayer` ao alterar velocidade (`0.75x` a `2.0x`).
- **DSP Audiófilo Compacto e AutoEQ:** equalizador paramétrico biquad (`31 Hz` a `16 kHz`) em grade numérica **2x5 sem barras deslizantes** (`KrillionValueStepper`), com **Peaking / Low-Shelf / High-Shelf**, importador **AutoEQ (`.txt`)**, curva **Harman**, preset em dropdown, pré-amp (`-12` a `+12 dB`), **ReplayGain** (Vorbis e ID3v2 `TXXX`), crossfeed, balanço L/R e limiter suave anti-clipping.
- **Reprodução Gapless e Segundo Plano:** transição contínua entre faixas de mesmo formato no `AudioTrack`, `ForegroundService`, `MediaSession` (tela de bloqueio e Bluetooth/AVRCP), `AudioFocus`, pausa automática ao desconectar fones, **Shuffle**, **Repeat (Off/All/One)** e **Tocar a Seguir**.
- **Biblioteca Unificada, Playlists e Tagging:** linha única no topo unindo modo (`Faixas`/`Álbuns`/`Artistas`/`Pastas`/`Playlists`) e filtros editáveis em dropdown, busca flutuante, capas em cache, aba dedicada de **Tags** com **Auto-Tag (MusicBrainz + Cover Art Archive)** e **confirmação de diff antes de substituir metadados**, `.m3u8` e importador local de **CSV do Spotify**.
- **Letras `.lrc`, Dropdowns e Loop A-B:** letras sincronizadas locais ou via **LRCLIB** (opt-in, gratuito e sem API key), toque para avançar, velocidade e sleep timer em dropdowns e repetição A-B.

## Referência Ideal e Comparativo
- **Referência:** Neutron / USB Audio Player PRO + Poweramp + MusicBrainz Picard
- **Já atendido:** pipeline Hi-Res Float32, passthrough USB DAC bit-perfect (Android 14+), reprodução gapless, serviço `MediaSession`, EQ paramétrico compacto de 10 bandas, importação AutoEQ `.txt`, preset Harman, ReplayGain, crossfeed, balanço, limiter suave, `.m3u8` + CSV do Spotify, letras `.lrc` (LRCLIB opt-in) e aba Tags (MusicBrainz/CAA opt-in com diff).
- **Próximos marcos ideais:** driver USB Audio Class (UAC) direto para Android < 14 e suporte a DSD/DoP, escrita in-place de tags nos arquivos (FLAC/MP3/Opus), playlists dinâmicas inteligentes, seekbar com waveform e streaming LAN Subsonic/Navidrome.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:music:testDebugUnitTest :apps:music:assembleDebug
adb install -r "apks\debug\krillion-music-debug.apk"
```
