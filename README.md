<div align="center">

<img src="assets/icons/manager.svg" alt="Krillion Manager" width="112" />

# KrillionApps

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Suíte de aplicativos Android de código aberto (**GNU GPLv3**), focada em funcionamento local, armazenamento privado e zero telemetria.

Os apps utilizam uma base visual única em **Jetpack Compose**: temas AMOLED (`#000000` / `#FF6D1A`) e Claro (`#FFFFFF` / `#5A5E66`), ícones adaptativos com suporte a *Themed Icons* (Android 13+), configurações padronizadas e tradução completa em Português (Brasil) e Inglês (US).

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
| <img src="assets/icons/manager.svg" alt="Krillion Manager" width="44" /> | **Krillion Manager** | `v0.1.0` | Catálogo do projeto, verificador de updates via GitHub Releases, instalador de APK com SHA-256 e gerenciador de backups locais. | [Ver README](apps/manager/README.md) |
| <img src="assets/icons/calculator.svg" alt="Calculator" width="44" /> | **Calculator** | `v0.1.0` | Calculadora científica, gráficos em `Canvas`, histórico e resolução simbólica/numérica offline. | [Ver README](apps/calculator/README.md) |
| <img src="assets/icons/notes.svg" alt="Notes" width="44" /> | **Notes** | `v0.1.0` | Editor offline com Markdown, checklists, desenho vetorial, pastas, filtros, PIN e exportação para PDF. | [Ver README](apps/notes/README.md) |
| <img src="assets/icons/tasks.svg" alt="Tasks" width="44" /> | **Tasks** | `v0.1.0` | Gerenciador de tarefas e subtarefas com listas, recorrência, prioridades e widget na tela inicial. | [Ver README](apps/tasks/README.md) |
| <img src="assets/icons/clock.svg" alt="Clock" width="44" /> | **Clock** | `v0.1.0` | Relógio analógico/digital, fusos horários, alarmes recorrentes, múltiplos timers e cronômetro com parciais. | [Ver README](apps/clock/README.md) |
| <img src="assets/icons/sysinfo.svg" alt="System Info" width="44" /> | **System Info** | `v0.1.0` | Diagnóstico do aparelho: sistema, segurança, saúde da bateria, CPU/GPU, tela, câmeras, codecs e sensores ao vivo. | [Ver README](apps/sysinfo/README.md) |
| <img src="assets/icons/calendar.svg" alt="Calendar" width="44" /> | **Calendar** | `v0.1.0` | Visão mensal, agenda de eventos recorrentes e importação/exportação `.ics` (RFC 5545). | [Ver README](apps/calendar/README.md) |

---

## Arquitetura e Interoperabilidade

- **Armazenamento local:** dados gravados no diretório privado de cada app com escrita atômica (`AtomicFileStore`) e serialização JSON própria (`KrillionJson`), sem dependência de nuvem.
- **Integração entre apps (`ACTION_SEND`):** **Calculator**, **Clock**, **System Info**, **Calendar** e **Tasks** exportam cálculos, parciais, diagnósticos e agendas direto para **Notes** ou **Tasks**.
- **Formatos abertos e SAF:** backups em JSON (**Notes**, **Tasks**, **Clock**, **Calendar**), exportação em PDF/Markdown (**Notes**, **System Info**) e iCalendar `.ics` (**Calendar**).
- **Novo módulo:** siga o guia em [docs/APP_TEMPLATE.md](docs/APP_TEMPLATE.md).

---

<details>
<summary><strong>Roadmap - próximos apps planejados (12)</strong></summary>

| Categoria | Apps |
| :--- | :--- |
| **Mídia** | Music *(codecs customizados)*, Video, Gallery, Camera |
| **Comunicação** | Messages, Phone, Contacts, Email |
| **Sistema** | Files, App Freezer, App Manager *(estilo Canta)* |
| **Utilitários** | Weather *(Open-Meteo)* |

</details>

---

## Estrutura do Repositório

```text
KrillionApps/
├── core/
│   ├── common/         # Preferências locais, AtomicFileStore, KrillionJson, KrillionShareHelper e LauncherIconSwitcher
│   └── designsystem/   # Temas AMOLED/Claro, transição de tema, KrillionActivity, KrillionChrome, KrillionDialogs e Spinner
├── apps/
│   ├── manager/        # Krillion Manager (:apps:manager)
│   ├── calculator/     # Calculator (:apps:calculator)
│   ├── notes/          # Notes (:apps:notes)
│   ├── tasks/          # Tasks (:apps:tasks)
│   ├── clock/          # Clock (:apps:clock)
│   ├── sysinfo/        # System Info (:apps:sysinfo)
│   └── calendar/       # Calendar (:apps:calendar)
├── docs/
│   └── APP_TEMPLATE.md # Modelo base para novos módulos do projeto
├── assets/
│   ├── Krillion.png    # Mascote original
│   └── icons/          # Ícones SVG dos aplicativos
├── gradle/
│   └── libs.versions.toml
└── LICENSE             # GNU GPLv3
```

---

## Build e Testes

No Windows (PowerShell), defina `JAVA_HOME` apontando para o JBR do Android Studio (JDK 17/21):

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"

# Executar todos os testes unitários
.\gradlew.bat :core:common:testDebugUnitTest :apps:manager:testDebugUnitTest :apps:calculator:testDebugUnitTest :apps:notes:testDebugUnitTest :apps:tasks:testDebugUnitTest :apps:clock:testDebugUnitTest :apps:sysinfo:testDebugUnitTest :apps:calendar:testDebugUnitTest

# Gerar todos os APKs Debug
.\gradlew.bat :apps:manager:assembleDebug :apps:calculator:assembleDebug :apps:notes:assembleDebug :apps:tasks:assembleDebug :apps:clock:assembleDebug :apps:sysinfo:assembleDebug :apps:calendar:assembleDebug
```
