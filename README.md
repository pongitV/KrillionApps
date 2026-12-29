<div align="center">

<img src="assets/icons/manager.svg" alt="Krillion Manager" width="112" />

# KrillionApps

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Suíte de aplicativos Android de código aberto (**GNU GPLv3**), focada em funcionamento local, armazenamento privado e zero telemetria.

Os apps compartilham uma base única em **Jetpack Compose**: tema escuro AMOLED em tons profundos de preto (`#000000`..`#101010` / `#FF6D1A`) e Claro (`#FFFFFF` / `#5A5E66`), tela de carregamento com mascote camarão, ícones adaptativos centralizados com suporte a *Themed Icons* (Android 13+), tamanho e posição padronizados de ícones de barra, grade editável e ordenação persistentes (`KrillionGridSortDialog`), campos numéricos diretos (`KrillionDirectNumberInput`), confirmação ao excluir filtros, seletores de app padrão nas Configurações, busca via **FAB flutuante**, barras de ação unificadas (`KrillionActionInputBar`), exportar/importar centralizado em Configurações (`KrillionSettingsScreen`), tokens padronizados (`KrillionTokens`) e tradução completa em Português (Brasil) e Inglês (US).

<p>
  <img src="https://img.shields.io/badge/Kotlin-2.3.0-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Android-API%2026%2B-3DDC84?style=for-the-badge&logo=android&logoColor=black" alt="Android API 26+" />
  <img src="https://img.shields.io/badge/Gradle-9.3.1-02303A?style=for-the-badge&logo=gradle&logoColor=white" alt="Gradle" />
  <img src="https://img.shields.io/badge/License-GPLv3-FF7A22?style=for-the-badge&logo=gnu&logoColor=white" alt="GNU GPLv3" />
</p>

</div>

---

## Apps disponíveis

| Ícone | App | Versão | Descrição | Documentação |
| :---: | :--- | :---: | :--- | :--- |
| <img src="assets/icons/manager.svg" alt="Krillion Manager" width="44" /> | **Krillion Manager** | `v0.3.0` | Catálogo de 24 apps, backup universal criptografado (`.krillion-backup`), atualização em lote via Shizuku, idioma global e alto contraste, instalador SHA-256 e limpeza automática de APKs. | [Ver README](apps/manager/README.md) |
| <img src="assets/icons/freezer.svg" alt="App Freezer" width="44" /> | **App Freezer** | `v0.2.4` | Congelador estilo Hail com abas `Unfrozen`, `Frozen` e `Policy`, tempo de auto-freeze customizável, ícones reais, whitelist e modos Disable, Suspend e Hide. | [Ver README](apps/freezer/README.md) |
| <img src="assets/icons/appmanager.svg" alt="App Manager" width="44" /> | **App Manager** | `v0.2.4` | Inspetor em tela cheia com abas deslizáveis, aba **AppOps**, debloat Canta/UAD-NG do GitHub com ícones e badges coloridos por recomendação, scanner de rastreadores e diff. | [Ver README](apps/appmanager/README.md) |
| <img src="assets/icons/calculator.svg" alt="Calculator" width="44" /> | **Calculator** | `v0.2.4` | Calculadora científica, gráficos em `Canvas`, matrizes `2x2`/`3x3`, solver simbólico/numérico, conversor de unidades, modo programador, datas e fórmulas. | [Ver README](apps/calculator/README.md) |
| <img src="assets/icons/calendar.svg" alt="Calendar" width="44" /> | **Calendar** | `v0.2.4` | Feriados mundiais (padrão Brasil com filtro de estado), eventos e aniversários do Google Calendar, visões mês/semana/3 dias/agenda, fusos por evento e `.ics` (RFC 5545). | [Ver README](apps/calendar/README.md) |
| <img src="assets/icons/camera.svg" alt="Camera" width="44" /> | **Camera** | `v0.2.4` | Câmera privada Camera2 sem GPS, fluxo explícito de permissão, separação Foto/Vídeo com controles de grade/modo/zoom, remoção EXIF, vídeo até 4K e nível. | [Ver README](apps/camera/README.md) |
| <img src="assets/icons/cleaner.svg" alt="Cleaner" width="44" /> | **Cleaner** | `v0.2.4` | Limpador offline estilo SD Maid SE / Pro: CorpseFinder, SystemCleaner, AppCleaner, Deduplicator SHA-256, StorageAnalyzer, Swiper Rápido e limites diretos. | [Ver README](apps/cleaner/README.md) |
| <img src="assets/icons/clock.svg" alt="Clock" width="44" /> | **Clock** | `v0.2.4` | Ciclo de sono no topo com ícone animado Sol/Lua e guia científico por idade, horário direto de fusos sem slider, alarmes, timers customizáveis e cronômetro CSV. | [Ver README](apps/clock/README.md) |
| <img src="assets/icons/email.svg" alt="Email" width="44" /> | **Email** | `v0.2.4` | Cliente IMAP/SMTP direto estilo K-9 Mail / Thunderbird com abas inferiores, caixa unificada, badges MIME, escudo contra pixels rastreadores e limpeza de URLs. | [Ver README](apps/email/README.md) |
| <img src="assets/icons/files.svg" alt="Files" width="44" /> | **Files** | `v0.2.4` | Explorador que abre na raiz do armazenamento, seletor nativo para imagens/vídeos via `FileProvider`, LocalSend v2 (LAN + HTTP/QR), treemap, Texto/Hex, `.kenc`, regex e `.zip`. | [Ver README](apps/files/README.md) |
| <img src="assets/icons/gallery.svg" alt="Gallery" width="44" /> | **Gallery** | `v0.2.4` | Timeline unificada de fotos e vídeos, capas de álbum 4x4, zoom travado, swipe horizontal, editor **Photo Studio** completo, remoção EXIF/GPS e cofre por PIN. | [Ver README](apps/gallery/README.md) |
| <img src="assets/icons/launcher.svg" alt="Launcher" width="44" /> | **Launcher** | `v0.2.4` | Tela inicial `HOME` com wallpaper real, grade customizável com drag-and-drop, widgets nativos redimensionáveis na tela, gaveta animada e recursos Nova + Smart + **Lawnchair**. | [Ver README](apps/launcher/README.md) |
| <img src="assets/icons/messages.svg" alt="Messages" width="44" /> | **Messages** | `v0.2.4` | Caixa SMS com abas inferiores, telas cheias de conversa e envio com contatos, respostas rápidas em menu, OTP com borda temática, anti-spam regex e agendamento. | [Ver README](apps/messages/README.md) |
| <img src="assets/icons/music.svg" alt="Music" width="44" /> | **Music** | `v0.2.4` | Hi-Res Float32 e FLAC limpo por padrão, USB DAC bit-perfect, espectrograma onda com camarões, letras LRCLIB ao deslizar na capa, Auto-Tag com preview, DSP em seções e true shuffle. | [Ver README](apps/music/README.md) |
| <img src="assets/icons/notes.svg" alt="Notes" width="44" /> | **Notes** | `v0.2.4` | Livros e capítulos em pastas reais Markdown, aba **Graph** interativa sem sobreposição, confirmação em toda a Lixeira, FAB com sombra, desenho vetorial, PIN e PDF/MD/JSON. | [Ver README](apps/notes/README.md) |
| <img src="assets/icons/phone.svg" alt="Phone" width="44" /> | **Phone** | `v0.2.4` | Discador T9 silencioso, Dual SIM, aba **Contatos** integrada (fusão do Contacts) com fixados, `+` nativo e notas sincronizadas no Notes, além de bloqueador com sugestões de spam. | [Ver README](apps/phone/README.md) |
| <img src="assets/icons/sysinfo.svg" alt="System Info" width="44" /> | **System Info** | `v0.2.4` | Amostragem contínua em tempo real com sparklines animados: SO, segurança, bateria, CPU/GPU, Wi-Fi Analyzer, benchmark local, tela/multi-touch, sensores e relatório MD. | [Ver README](apps/sysinfo/README.md) |
| <img src="assets/icons/tasks.svg" alt="Tasks" width="44" /> | **Tasks** | `v0.2.4` | Tarefas e subtarefas com cores semânticas por prioridade (Lista, Grade e Matriz de Eisenhower), datas naturais, Pomodoro com stats, recorrência e widget. | [Ver README](apps/tasks/README.md) |
| <img src="assets/icons/video.svg" alt="Video" width="44" /> | **Video** | `v0.2.4` | Motor Media3 ExoPlayer, biblioteca alinhada ao Music, PiP, loop A-B expandido e **Editor de Vídeo** estilo KineMaster (corte, reordenação drag-and-drop e exportação). | [Ver README](apps/video/README.md) |
| <img src="assets/icons/weather.svg" alt="Weather" width="44" /> | **Weather** | `v0.3.0` | Banner animado de camarão no mar por clima, ícones limpos, painel lunar detalhado, mapa de risco climático da cidade, Open-Meteo + MET Norway, IQA, pólen, UV e widget. | [Ver README](apps/weather/README.md) |
| <img src="assets/icons/vpn.svg" alt="VPN" width="44" /> | **VPN** | `v0.3.0` | Túnel WireGuard BYO, escudo DNS local, firewall por app, tile rápido e widget configurável. | [Ver README](apps/vpn/README.md) |
| <img src="assets/icons/recorder.svg" alt="Recorder" width="44" /> | **Recorder** | `v0.3.0` | Gravador de voz local WAV PCM (pausa real, forma de onda ao vivo e corte sem perdas) e M4A, capítulos, velocidade 0.75x a 2.0x e lixeira de 30 dias. | [Ver README](apps/recorder/README.md) |
| <img src="assets/icons/reader.svg" alt="Reader" width="44" /> | **Reader** | `v0.3.0` | Leitor local de PDF, EPUB, TXT, Markdown e CBZ com temas AMOLED/Escuro/Sépia/Papel, busca interna, marcadores e suporte a `ACTION_VIEW`. | [Ver README](apps/reader/README.md) |
| <img src="assets/icons/keyboard.svg" alt="Keyboard" width="44" /> | **Keyboard** | `v0.3.0` | Teclado customizável com PT-BR (`ç` e acentos), EN-US, símbolos, numérico, emojis, cores hex, modo uma mão, gestos de cursor e dicionário local. | [Ver README](apps/keyboard/README.md) |

---

## Comparativo com referências ideais

O acompanhamento detalhado das ondas concluídas e dos itens pendentes fica em [docs/ROADMAP.md](docs/ROADMAP.md).

| App | Referência ideal | Já entregue | Próximos marcos (nativos / externos) |
| :--- | :--- | :--- | :--- |
| **Krillion Manager** | Obtainium + F-Droid + Neo Backup | Catálogo 20 apps, até 300 Releases GitHub, hotfixes `A1`/`A2`, instalador SHA-256, limpeza automática de APK, `JobScheduler` | APKS/XAPK, backup automático agendado, feeds customizados |
| **App Freezer** | Hail + Ice Box | Abas `Unfrozen`/`Frozen`/`Policy`, auto-freeze customizável, ícones reais, whitelist, Disable/Suspend/Hide | Shizuku/Dhizuku/Device Owner nativo, auto-freeze via Accessibility |
| **App Manager** | MuntashirAkon App Manager + Canta | Aba AppOps, debloat Canta/UAD-NG do GitHub com ícones e badges coloridos, inspetor em tela cheia, scanner de SDKs, diff | IPC Shizuku direto, extrator/assinador de split-APK, firewall |
| **Calculator** | GeoGebra + WolframAlpha + NumWorks | Científico, gráficos, matrizes `2x2`/`3x3`, solver simbólico/ODE/Taylor, unidades, programador, preferências persistentes | Plots polares/implícitos, LaTeX, finanças/estatística avançada |
| **Calendar** | Etar + Fossify + Proton Calendar | Feriados mundiais (BR/estados), eventos e aniversários Google Calendar, mês/semana/3 dias/agenda, fusos, busca, `.ics` | Sincronização CalDAV/DAVx5 bidirecional |
| **Camera** | Open Camera + GrapheneOS Camera | Camera2 com permissão explícita, modos Foto/Vídeo separados, grade/zoom diretos, até 4K, strip EXIF/GPS, nível | RAW DNG, focus peaking, scanner QR, HDR/noite multi-frame |
| **Cleaner** | SD Maid SE / Pro | CorpseFinder, SystemCleaner, AppCleaner, Deduplicator SHA-256, StorageAnalyzer, Swiper Rápido, limites diretos | Limpeza automática de caches privados via Accessibility/Shizuku |
| **Clock** | Fossify Clock + Sleep as Android | Ciclo de sono no topo (Sol/Lua + guia científico por idade), fusos com horário direto, alarmes, timers customizáveis, CSV | Fade-in e desafios para dispensar alarme, detecção de sono por sensor |
| **Email** | FairEmail + Thunderbird (K-9) | Abas inferiores, IMAP/SMTP direto multi-provedor, caixa unificada, badges MIME, escudo pixel, limpeza URL | IMAP IDLE push, OAuth2, OpenPGP/Autocrypt, compositor HTML |
| **Files** | MiXplorer + Material Files + LocalSend | Raiz direta, chooser de galeria/vídeo (`FileProvider`), LocalSend v2 LAN + HTTP/QR, treemap, Texto/Hex, `.kenc`, regex, `.zip` | SMB/SFTP/FTP/WebDAV, 7z/tar/rar, browser root |
| **Gallery** | Aves Libre + Fossify + Ente | Timeline unificada fotos/vídeos, capas 4x4, zoom travado, swipe horizontal, editor Photo Studio, EXIF/GPS strip, cofre PIN | Mapa interativo offline, decodificação RAW/AVIF/JXL |
| **Launcher** | Nova + Smart Launcher 5 + Lawnchair | Wallpaper real, papel `HOME`, grade custom drag-and-drop, widgets nativos com resize na tela, busca expansível, pastas 2x2, dock multi-linha | Pacotes de ícones externos, backup agendado |
| **Messages** | QUIK (QKSMS) + Fossify Messages | Abas inferiores, telas cheias conversa/envio com contatos, quick replies em menu, OTP com borda temática, anti-spam regex | MMS/grupos, handler SMS padrão completo, ponte criptografada |
| **Music** | Neutron / UAPP + Poweramp + Picard | Hi-Res Float32/FLAC, USB DAC bit-perfect, espectrograma camarões, letras LRCLIB swipe, Auto-Tag preview, DSP em seções, true shuffle | Formatos APE/WavPack/TTA (FFmpeg), escrita in-place universal |
| **Notes** | Obsidian + Saber + Standard Notes | Livros/capítulos Markdown reais, aba Graph sem colisão, confirmação na Lixeira, FAB com sombra, desenho, PIN, PDF/MD/JSON | Notas de voz, sync local criptografado (WebDAV/Syncthing) |
| **Phone** | Fossify Phone + Samsung Phone + YACB | T9 silencioso, Dual SIM, aba Contatos integrada (fixados + `+` + notas no Notes), sugestão de spam em tela própria, regex | UI `InCallService` própria, gravação local, VoIP/SIP |
| **System Info** | DevCheck + AIDA64 + Castro | Amostragem contínua ao vivo, sparklines animados, SO/SELinux, bateria, CPU/GPU, Wi-Fi Analyzer, benchmark, tela/sensores | Overlay térmico/clock flutuante, analisador celular, wakelocks |
| **Tasks** | Tasks.org + Todoist + TickTick | Cores por prioridade (Lista/Grade/Eisenhower), NLP de datas, Pomodoro com stats, subtarefas, recorrência, widget | Sincronização CalDAV/Taskwarrior |
| **Video** | mpv-android + VLC + KineMaster | Media3 ExoPlayer, biblioteca estilo Music, PiP, A-B expandido, Editor de Vídeo (corte, reordenação drag-and-drop, exportação) | Backend libmpv/FFmpeg (DTS/AV1 legado), múltiplas faixas, SMB/LAN |
| **Weather** | Breezy Weather | Banner camarão no mar, ícones limpos, lua detalhada, mapa de risco climático da cidade, Open-Meteo + MET Norway, IQA/pólen/UV | Radar animado global de precipitação/vento |

> **Nota sobre o Krillion Contacts:** a partir da `v0.1.1`, os recursos de agenda foram fundidos dentro do **Krillion Phone**, e a pasta legada `apps/contacts/` foi removida na limpeza pós-`v0.2.4`.

---

## Arquitetura e Design System

- **Armazenamento local:** dados e preferências de tema/grade/opções persistidos no diretório privado de cada app com escrita atômica (`AtomicFileStore`) e serialização JSON própria (`KrillionJson`), sem dependência de nuvem.
- **Componentes compartilhados (`core:designsystem`):** `KrillionTokens`, `KrillionGridSortDialog`, `KrillionDirectNumberInput`, `KrillionDropdownSelector`, `KrillionEditableFilterBar` (com confirmação ao excluir filtro), `KrillionFloatingSearchFab` + `KrillionSearchDialog`, `KrillionActionInputBar`, `KrillionAppIcon`, `KrillionPermissionCard`, `KrillionBadge` e `KrillionValueStepper`.
- **Exportar e Importar centralizados:** ações de backup, importação, exportação e definição de app padrão ficam organizadas dentro de `KrillionSettingsScreen`.
- **Backup Universal e Acessibilidade Global (`v0.3.0`):** `KrillionSuiteBackupProvider` (IPC local verificado por assinatura) com arquivos `.krillion-backup` (ZIP + `KRB1` AES-256-GCM opcional), sincronização global de idioma e bordas de alto contraste via Manager, `KrillionBackToHomeHandler` nos 24 apps e semântica TalkBack (`krillionCanvasSemantics`) em visualizações `Canvas`.
- **Integração entre apps (`ACTION_SEND` / `ACTION_VIEW` / `ACTION_INSERT` / `ACTION_GET_CONTENT` / `RECORD_SOUND`):** **Calculator**, **Clock**, **System Info**, **Calendar**, **Phone**, **Tasks**, **Files**, **Reader** e **Recorder** integram-se diretamente com o sistema Android e com o restante da suíte.
- **Formatos abertos e SAF:** JSON, PDF/Markdown (**Notes**, **System Info**), CSV (**Clock**, **Phone**), `.vcf` (**Phone**), `.zip` (**Files**), `.ics` (**Calendar**), `.m3u8`/CSV (**Music**) e `.lrc` (**Music**).
- **Documentação técnica:** [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) (mapa do monorepo e catálogo de `:core`), [docs/APP_TEMPLATE.md](docs/APP_TEMPLATE.md) (novo módulo), [docs/ROADMAP.md](docs/ROADMAP.md) e histórico de planos em [docs/plans/](docs/plans/).

---

## Estrutura do Repositório

```text
KrillionApps/
├── .agents/
│   └── skills/
│       └── krillion-unslop/ # Regras de UI compacta e sem rolagem horizontal
├── core/
│   ├── common/              # Preferências locais, AtomicFileStore, KrillionJson, KrillionShareHelper e LauncherIconSwitcher
│   └── designsystem/        # Tema AMOLED preto profundo/Claro, KrillionTokens, grade/ordenação, loading camarão e badges
├── apps/
│   ├── manager/             # Krillion Manager (:apps:manager)
│   ├── freezer/             # App Freezer (:apps:freezer)
│   ├── appmanager/          # App Manager (:apps:appmanager)
│   ├── calculator/          # Calculator (:apps:calculator)
│   ├── calendar/            # Calendar (:apps:calendar)
│   ├── camera/              # Camera (:apps:camera)
│   ├── cleaner/             # Cleaner (:apps:cleaner)
│   ├── clock/               # Clock (:apps:clock)
│   ├── email/               # Email (:apps:email)
│   ├── files/               # Files (:apps:files)
│   ├── gallery/             # Gallery (:apps:gallery)
│   ├── launcher/            # Launcher (:apps:launcher)
│   ├── messages/            # Messages (:apps:messages)
│   ├── music/               # Music (:apps:music)
│   ├── notes/               # Notes (:apps:notes)
│   ├── phone/               # Phone + Contatos integrados (:apps:phone)
│   ├── sysinfo/             # System Info (:apps:sysinfo)
│   ├── tasks/               # Tasks (:apps:tasks)
│   ├── video/               # Video + Editor (:apps:video)
│   └── weather/             # Weather (:apps:weather)
├── tools/
│   ├── krillion-emulator/   # Bancada de emulação Android (PowerShell CLI + GUI WPF) para testes locais no PC
│   └── publish-release.ps1  # Publicação direta de APKs locais no GitHub Releases
├── apks/
│   ├── debug/               # APKs Debug (krillion-<app>-debug.apk, ignorado pelo Git)
│   └── release/             # APKs Release com R8 (krillion-<app>-release.apk, ~92% menores)
├── docs/
│   ├── APP_TEMPLATE.md      # Modelo base para novos módulos do projeto
│   └── ROADMAP.md           # Registro das ondas concluídas e próximos marcos
├── assets/
│   ├── Krillion.png         # Mascote original
│   └── icons/               # Ícones SVG dos aplicativos
├── gradle/
│   └── libs.versions.toml
└── LICENSE                  # GNU GPLv3
```

---

## Build, Testes e Distribuição

No Windows (PowerShell), defina `JAVA_HOME` apontando para a pasta `jbr` do Android Studio (JDK 17/21):

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"

# Executar todos os testes unitários (core + apps)
.\gradlew.bat testAllDebug

# Gerar todos os APKs Debug na pasta apks/debug/
.\gradlew.bat assembleAllDebug

# Publicar um APK compilado localmente direto no GitHub Releases
pwsh -File tools\publish-release.ps1 -Tag "v0.1.1.A5" -Title "Krillion Launcher v0.1.1.A5" -Files "apks\debug\krillion-launcher-debug.apk"
```

Todos os APKs gerados via `assembleDebug` ou `assembleAllDebug` ficam reunidos na raiz em `apks/debug/` com o padrão `krillion-<app>-debug.apk`. Use `.\gradlew.bat cleanApks` para limpar essa pasta.

> **Importante sobre o Krillion Manager:** a pasta `apks/debug/` é local e ignorada pelo Git. No celular, o **Krillion Manager** consulta **GitHub Releases** (`pongitV/KrillionApps`, até 300 releases) e suporta versões de hotfix (`v0.1.1.A`..`Z`, depois `v0.1.1.A1`, `v0.1.1.A2`, ...). Para que as últimas versões apareçam no Manager, compile localmente e publique os APKs usando `tools/publish-release.ps1`.
