<div align="center">

<img src="assets/icons/manager.svg" alt="Krillion Manager" width="112" />

# KrillionApps

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Suíte de aplicativos Android de código aberto (**GNU GPLv3**), focada em funcionamento local, armazenamento privado e zero telemetria.

Os apps compartilham uma base única em **Jetpack Compose**: temas AMOLED (`#000000` / `#FF6D1A`) e Claro (`#FFFFFF` / `#5A5E66`), ícones adaptativos centralizados com suporte a *Themed Icons* (Android 13+), seletores por **menu dropdown** sem rolagem horizontal de filtros, busca via **FAB flutuante**, barras de ação unificadas (`KrillionActionInputBar`), exportar/importar centralizado em Configurações (`KrillionSettingsScreen`), tokens padronizados (`KrillionTokens`) e tradução completa em Português (Brasil) e Inglês (US).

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
| <img src="assets/icons/manager.svg" alt="Krillion Manager" width="44" /> | **Krillion Manager** | `v0.1.0` | Catálogo do projeto, updates via GitHub Releases (checagem diária em background via `JobScheduler`), instalador SHA-256 e retenção de backups locais. | [Ver README](apps/manager/README.md) |
| <img src="assets/icons/calculator.svg" alt="Calculator" width="44" /> | **Calculator** | `v0.1.0` | Calculadora científica, gráficos em `Canvas`, matrizes `2x2`/`3x3`, solver simbólico/numérico, conversor de unidades, modo programador e fórmulas. | [Ver README](apps/calculator/README.md) |
| <img src="assets/icons/notes.svg" alt="Notes" width="44" /> | **Notes** | `v0.1.0` | Editor local com Markdown, wikilinks, grafo interativo, busca regex, checklists, desenho vetorial, pastas, templates, PIN e exportação PDF/MD/JSON. | [Ver README](apps/notes/README.md) |
| <img src="assets/icons/tasks.svg" alt="Tasks" width="44" /> | **Tasks** | `v0.1.0` | Tarefas e subtarefas com visão Kanban, matriz de Eisenhower, datas em linguagem natural, Pomodoro com estatísticas, recorrência e widget. | [Ver README](apps/tasks/README.md) |
| <img src="assets/icons/clock.svg" alt="Clock" width="44" /> | **Clock** | `v0.1.0` | Relógio analógico/digital com ícone animado, fusos horários, alarmes recorrentes, múltiplos timers, cronômetro e exportação CSV em Configurações. | [Ver README](apps/clock/README.md) |
| <img src="assets/icons/sysinfo.svg" alt="System Info" width="44" /> | **System Info** | `v0.1.0` | Diagnóstico completo: SO, segurança, saúde da bateria, CPU/GPU, analisador Wi-Fi, benchmark local, tela/multi-touch, sensores ao vivo e relatório MD. | [Ver README](apps/sysinfo/README.md) |
| <img src="assets/icons/calendar.svg" alt="Calendar" width="44" /> | **Calendar** | `v0.1.0` | Visão mensal, semanal, grade de 3 dias e agenda com fuso independente por evento, busca global, horários livres e `.ics` (RFC 5545). | [Ver README](apps/calendar/README.md) |
| <img src="assets/icons/contacts.svg" alt="Contacts" width="44" /> | **Contacts** | `v0.1.0` | Agenda local com favoritos, grupos editáveis, campos extras, mesclagem de duplicados, aniversários no Calendar/ICS, QR vCard e `.vcf`. | [Ver README](apps/contacts/README.md) |
| <img src="assets/icons/files.svg" alt="Files" width="44" /> | **Files** | `v0.1.0` | Explorador local, SAF e LocalSend v2 (LAN + HTTP/QR) com treemap de espaço, visualizador Texto/Hex, `.kenc`, regex em lote, duplicados e `.zip`. | [Ver README](apps/files/README.md) |
| <img src="assets/icons/weather.svg" alt="Weather" width="44" /> | **Weather** | `v0.1.0` | Previsão FOSS via Open-Meteo com fallback MET Norway, alertas severos locais, widget nativo, IQA, pólen, UV/efemérides e fase lunar. | [Ver README](apps/weather/README.md) |
| <img src="assets/icons/appmanager.svg" alt="App Manager" width="44" /> | **App Manager** | `v0.1.0` | Inspetor com ícones reais, snapshot/diff de versões e permissões, scanner de rastreadores, debloat estilo Canta e scripts ADB/Root. | [Ver README](apps/appmanager/README.md) |
| <img src="assets/icons/freezer.svg" alt="App Freezer" width="44" /> | **App Freezer** | `v0.1.0` | Congelador estilo Hail com ícones reais, atalhos fixados de 1 toque, grupos por tag, whitelist, lotes e modos Disable, Suspend e Hide. | [Ver README](apps/freezer/README.md) |
| <img src="assets/icons/gallery.svg" alt="Gallery" width="44" /> | **Gallery** | `v0.1.0` | Galeria local com editor não destrutivo, agrupamento GPS, detector de duplicadas, filtros editáveis, remoção EXIF/GPS e cofre privado por PIN. | [Ver README](apps/gallery/README.md) |
| <img src="assets/icons/music.svg" alt="Music" width="44" /> | **Music** | `v0.1.0` | Motor Hi-Res Float32, USB DAC bit-perfect (API 34+), playlists inteligentes, waveform, EQ numérico 10 bandas/AutoEQ, `.m3u8`/Spotify e Tags/LRCLIB. | [Ver README](apps/music/README.md) |
| <img src="assets/icons/video.svg" alt="Video" width="44" /> | **Video** | `v0.1.0` | Reprodutor local com Picture-in-Picture (PiP), gestos estilo mpv, legendas `.srt`/`.vtt`/`.ass` com atraso/escala, velocidade e loop A-B. | [Ver README](apps/video/README.md) |
| <img src="assets/icons/camera.svg" alt="Camera" width="44" /> | **Camera** | `v0.1.0` | Câmera privada Camera2 sem GPS, remoção EXIF, obturador/foco manual, histograma com alerta de clipping, perfis de vídeo até 4K e nível. | [Ver README](apps/camera/README.md) |
| <img src="assets/icons/phone.svg" alt="Phone" width="44" /> | **Phone** | `v0.1.0` | Discador T9 local, Dual SIM, discagem rápida, filtros editáveis, importação de lista spam (`.txt`/`.csv`) e bloqueio por regex. | [Ver README](apps/phone/README.md) |
| <img src="assets/icons/messages.svg" alt="Messages" width="44" /> | **Messages** | `v0.1.0` | Caixa SMS local com extrator de OTP, limpeza em 1 toque de OTPs > 24h, regras anti-spam por regex, agendamento e modelos rápidos. | [Ver README](apps/messages/README.md) |
| <img src="assets/icons/email.svg" alt="Email" width="44" /> | **Email** | `v0.1.0` | Cliente IMAP/SMTP direto com caixa unificada multi-conta, badges de anexos MIME, escudo contra pixels rastreadores e limpeza de URLs. | [Ver README](apps/email/README.md) |
| <img src="assets/icons/launcher.svg" alt="Launcher" width="44" /> | **Launcher** | `v0.1.0` | Tela inicial offline unindo Nova Launcher e Smart Launcher 5: categorias automáticas, zona do polegar, grade/dock, pastas, gestos e busca com matemática inline. | [Ver README](apps/launcher/README.md) |

---

## Comparativo com referências ideais

O acompanhamento detalhado das ondas concluídas e dos itens pendentes fica em [docs/ROADMAP.md](docs/ROADMAP.md).

| App | Referência ideal | Já entregue | Próximos marcos (nativos / externos) |
| :--- | :--- | :--- | :--- |
| **Manager** | Obtainium + F-Droid + Neo Backup | Releases GitHub, instalador SHA-256, retenção de backups, check diário `JobScheduler` | APKS/XAPK, backup automático agendado, feeds customizados |
| **Calculator** | GeoGebra + WolframAlpha + NumWorks | Científico, gráficos, matrizes `2x2`/`3x3`, solver simbólico/ODE/Taylor, unidades, programador | Plots polares/implícitos, LaTeX, finanças/estatística avançada |
| **Notes** | Obsidian + Saber + Standard Notes | Markdown, wikilinks/backlinks, grafo interativo, busca regex, canvas, checklists, PIN, PDF/MD/JSON | Notas de voz, sync local criptografado (WebDAV/Syncthing) |
| **Tasks** | Tasks.org + Todoist + TickTick | Kanban, matriz Eisenhower, NLP de datas, Pomodoro com stats, subtarefas, recorrência, widget | Sincronização CalDAV/Taskwarrior |
| **Clock** | Fossify Clock + Sleep as Android | Ícone animado, fusos/reunião, alarmes/grupos, múltiplos timers, cronômetro, exportação CSV | Fade-in e desafios para dispensar alarme, ciclo de sono |
| **System Info** | DevCheck + AIDA64 + Castro | SO/SELinux, saúde da bateria, CPU/GPU, Wi-Fi Analyzer, benchmark CPU/I/O, tela/multi-touch, sensores | Overlay térmico/clock flutuante, analisador celular, wakelocks |
| **Calendar** | Etar + Fossify + Proton Calendar | Mês, semana ISO, grade 3 dias, fuso por evento, busca global, agenda, horários livres, `.ics` | Sincronização CalDAV/DAVx5 |
| **Contacts** | Fossify Contacts + Simple Contacts | Favoritos, grupos, campos extras, duplicados, aniversários no Calendar/ICS, QR vCard, `.vcf` | CardDAV, foto + Caller ID integrado ao Phone, cofre criptografado |
| **Files** | MiXplorer + Material Files + LocalSend | Local/SAF, LocalSend v2 LAN + HTTP/QR, treemap visual, viewer Texto/Hex, `.kenc`, regex, `.zip` | SMB/SFTP/FTP/WebDAV, 7z/tar/rar, browser root |
| **Weather** | Breezy Weather | Open-Meteo + fallback MET Norway, alertas severos, widget, IQA, pólen, UV/efemérides, fase lunar | Mapa radar interativo de chuva/vento |
| **App Manager** | MuntashirAkon App Manager + Canta | Ícones reais, snapshot/diff, scanner de SDKs, debloat Canta, inspetor, scripts ADB/Root | IPC Shizuku direto, extrator/assinador de split-APK, AppOps/firewall |
| **App Freezer** | Hail + Ice Box | Ícones reais, atalhos fixados, grupos por tag, lotes, whitelist, Disable/Suspend/Hide | Shizuku/Dhizuku/Device Owner nativo, auto-freeze via Accessibility |
| **Gallery** | Aves Libre + Fossify + Ente | Editor não destrutivo, clusters GPS, duplicadas, zoom, álbuns, EXIF/GPS strip, cofre PIN | Mapa interativo offline, decodificação RAW/AVIF/JXL |
| **Music** | Neutron / UAPP + Poweramp + Picard | Hi-Res Float32, USB DAC bit-perfect, UAC/DSD/DoP (NDK), TPDF, FIR, ReplayGain scanner, escrita MP3/FLAC, Subsonic LAN | Formatos APE/WavPack/TTA (FFmpeg) |
| **Video** | mpv-android + VLC + Nova Player | PiP, gestos estilo mpv, `.srt`/`.vtt`/`.ass` com atraso/escala, velocidade, A-B | Backend libmpv/FFmpeg (MKV/HEVC/AV1/DTS), múltiplas faixas, SMB/LAN |
| **Camera** | Open Camera + GrapheneOS Camera | Camera2, obturador/foco manual, histograma com clipping, perfis vídeo até 4K, strip EXIF/GPS, nível | RAW DNG, focus peaking, scanner QR, HDR/noite multi-frame |
| **Phone** | Fossify Phone + YACB | Discador T9, Dual SIM, discagem rápida, filtros, lista spam `.txt`/`.csv`, bloqueio regex | UI `InCallService` própria, gravação local, VoIP/SIP |
| **Messages** | QUIK (QKSMS) + Fossify Messages | Caixa SMS, OTP + limpeza > 24h, anti-spam regex, agendamento, templates | MMS/grupos, handler SMS padrão completo, ponte criptografada |
| **Email** | FairEmail + Thunderbird (K-9) | IMAP/SMTP direto, caixa unificada, badges MIME, escudo pixel, limpeza URL | IMAP IDLE push, OAuth2, OpenPGP/Autocrypt, compositor HTML |
| **Launcher** | Nova Launcher + Smart Launcher 5 | Categorias automáticas, zona do polegar, grade/dock/formatos, pastas, gestos, ocultar/renomear, busca com cálculo inline | Pacotes de ícones externos, widgets na Home, backup agendado |

---

## Arquitetura e Design System

- **Armazenamento local:** dados gravados no diretório privado de cada app com escrita atômica (`AtomicFileStore`) e serialização JSON própria (`KrillionJson`), sem dependência de nuvem.
- **Componentes compartilhados (`core:designsystem`):** `KrillionTokens`, `KrillionDropdownSelector`, `KrillionEditableFilterBar` (dropdown vertical sem rolagem horizontal), `KrillionFloatingSearchFab` + `KrillionSearchDialog`, `KrillionActionInputBar` (barra unificada com botão animado `Check` / `X`), `KrillionAppIcon`, `KrillionPermissionCard`, `KrillionBadge` e `KrillionValueStepper`.
- **Exportar e Importar centralizados:** ações de backup, importação e exportação de dados ficam organizadas dentro de `KrillionSettingsScreen`.
- **Integração entre apps (`ACTION_SEND`):** **Calculator**, **Clock**, **System Info**, **Calendar** e **Tasks** enviam cálculos, parciais, diagnósticos e agendas direto para **Notes** ou **Tasks**.
- **Formatos abertos e SAF:** JSON, PDF/Markdown (**Notes**, **System Info**), CSV (**Clock**, **Phone**), `.vcf` (**Contacts**), `.zip` (**Files**), `.ics` (**Calendar**, **Contacts**), `.m3u8`/CSV (**Music**) e `.lrc` (**Music**).
- **Novo módulo:** siga o guia em [docs/APP_TEMPLATE.md](docs/APP_TEMPLATE.md).

---

## Estrutura do Repositório

```text
KrillionApps/
├── .agents/
│   └── skills/
│       └── krillion-unslop/ # Regras de UI compacta e sem rolagem horizontal
├── core/
│   ├── common/              # Preferências locais, AtomicFileStore, KrillionJson, KrillionShareHelper e LauncherIconSwitcher
│   └── designsystem/        # Temas AMOLED/Claro, KrillionTokens, KrillionActionInputBar, dropdowns, busca flutuante e badges
├── apps/
│   ├── manager/             # Krillion Manager (:apps:manager)
│   ├── calculator/          # Calculator (:apps:calculator)
│   ├── notes/               # Notes (:apps:notes)
│   ├── tasks/               # Tasks (:apps:tasks)
│   ├── clock/               # Clock (:apps:clock)
│   ├── sysinfo/             # System Info (:apps:sysinfo)
│   ├── calendar/            # Calendar (:apps:calendar)
│   ├── contacts/            # Contacts (:apps:contacts)
│   ├── files/               # Files (:apps:files)
│   ├── weather/             # Weather (:apps:weather)
│   ├── appmanager/          # App Manager (:apps:appmanager)
│   ├── freezer/             # App Freezer (:apps:freezer)
│   ├── gallery/             # Gallery (:apps:gallery)
│   ├── music/               # Music (:apps:music)
│   ├── video/               # Video (:apps:video)
│   ├── camera/              # Camera (:apps:camera)
│   ├── phone/               # Phone (:apps:phone)
│   ├── messages/            # Messages (:apps:messages)
│   ├── email/               # Email (:apps:email)
│   └── launcher/            # Launcher (:apps:launcher)
├── tools/
│   └── krillion-emulator/   # Bancada de emulação Android (PowerShell CLI + GUI WPF) para testes locais no PC
├── apks/
│   └── debug/               # Todos os APKs Debug (krillion-<app>-debug.apk, ignorado pelo Git)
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
```

Todos os APKs gerados via `assembleDebug` ou `assembleAllDebug` ficam reunidos na raiz em `apks/debug/` com o padrão `krillion-<app>-debug.apk`. Use `.\gradlew.bat cleanApks` para limpar essa pasta.

> **Importante sobre o Krillion Manager:** a pasta `apks/debug/` é local e ignorada pelo Git. No celular, o **Krillion Manager** consulta **GitHub Releases** (`pongitV/KrillionApps`). Para que as últimas versões apareçam no Manager, é necessário publicar os APKs em uma nova Release no GitHub (ou copiar os arquivos de `apks/debug/` diretamente para o aparelho).
