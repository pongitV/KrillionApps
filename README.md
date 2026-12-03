<div align="center">

<img src="assets/icons/manager.svg" alt="Krillion Manager" width="112" />

# KrillionApps

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Pack de aplicativos Android **100% FOSS**, privados, modulares e sem telemetria sob licença **GNU GPLv3**.

Todos os apps compartilham o mesmo design system (**AMOLED preto puro** com laranja camarão `#FF6D1A` e **claro branco puro** com cinza `#5A5E66`, transição líquida Lua/Sol, ícones adaptativos dinâmicos + camada `<monochrome>` para Ícones com Tema do Android 13+, animação padrão de carregamento do camarão, tela dedicada de Configurações e suporte a **English (US)** e **Português (Brasil)**).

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
| <img src="assets/icons/manager.svg" alt="Krillion Manager" width="44" /> | **Krillion Manager** | `v0.1.0` | Hub central do pack: catálogo, instalador interno com SHA-256, updates via GitHub Releases e backups de APKs. | [Ver README](apps/manager/README.md) |
| <img src="assets/icons/calculator.svg" alt="Calculator" width="44" /> | **Calculator** | `v0.1.0` | Calculadora científica, gráficos interativos, histórico e solucionador simbólico/numérico 100% offline. | [Ver README](apps/calculator/README.md) |
| <img src="assets/icons/notes.svg" alt="Notes" width="44" /> | **Notes** | `v0.1.0` | Notas completas offline com Markdown, checklists, desenho à mão, modelos de folha, pastas, filtros, PIN e exportação PDF. | [Ver README](apps/notes/README.md) |
| <img src="assets/icons/tasks.svg" alt="Tasks" width="44" /> | **Tasks** | `v0.1.0` | Tarefas locais com listas, prioridades, subtarefas, recorrência, filtros e widget nativo na tela inicial. | [Ver README](apps/tasks/README.md) |
| <img src="assets/icons/clock.svg" alt="Clock" width="44" /> | **Clock** | `v0.1.0` | Relógio analógico/digital, fusos mundiais, alarmes recorrentes, múltiplos timers e cronômetro com parciais. | [Ver README](apps/clock/README.md) |
| <img src="assets/icons/sysinfo.svg" alt="System Info" width="44" /> | **System Info** | `v0.1.0` | Monitor local de RAM, armazenamento, bateria, CPU, tela, sensores ao vivo e exportação de relatório Markdown. | [Ver README](apps/sysinfo/README.md) |
| <img src="assets/icons/calendar.svg" alt="Calendar" width="44" /> | **Calendar** | `v0.1.0` | Calendário mensal, agenda futura, eventos recorrentes e importação/exportação `.ics` (RFC 5545) via SAF. | [Ver README](apps/calendar/README.md) |

---

## Interoperabilidade Local & Templates

- **Zero rede / Zero nuvem**: todos os dados ficam no armazenamento interno privado de cada app usando escrita atômica (`AtomicFileStore`) + codec JSON puro (`KrillionJson`).
- **Compartilhamento entre apps (`ACTION_SEND` `text/plain`)**:
  - **Calculator** envia contas/resultados; **Clock** envia parciais de voltas; **System Info** envia diagnóstico em Markdown; **Calendar** e **Tasks** compartilham compromissos e checklists.
  - **Notes** e **Tasks** recebem textos/checklists compartilhados diretamente pelo seletor padrão do Android, abrindo o editor ou criando uma tarefa estruturada.
- **Padrões abertos e SAF**: backup JSON local em **Notes**, **Tasks**, **Clock** e **Calendar**, PDF em **Notes**, Markdown em **Notes**/**System Info** e `.ics` em **Calendar**.
- **Template para novos módulos**: consulte [docs/APP_TEMPLATE.md](docs/APP_TEMPLATE.md).

---

<details>
<summary><strong>Roadmap - próximos apps planejados do pack (12)</strong></summary>

| Categoria | Apps |
| :--- | :--- |
| **Mídia** | Music *(codecs custom)*, Video, Gallery, Camera |
| **Comunicação** | Messages, Phone, Contacts, Email |
| **Sistema** | Files, App Freezer, App Manager *(estilo Canta)* |
| **Utilitários** | Weather *(Open-Meteo)* |

</details>

---

## Estrutura do Monorepo

```text
KrillionApps/
├── core/
│   ├── common/         # Preferências locais, AtomicFileStore, KrillionJson, KrillionShareHelper e LauncherIconSwitcher
│   └── designsystem/   # Tema AMOLED/Branco, transição líquida, KrillionActivity, KrillionChrome, KrillionDialogs e Spinner
├── apps/
│   ├── manager/        # Krillion Manager (:apps:manager)
│   ├── calculator/     # Calculator (:apps:calculator)
│   ├── notes/          # Notes (:apps:notes)
│   ├── tasks/          # Tasks (:apps:tasks)
│   ├── clock/          # Clock (:apps:clock)
│   ├── sysinfo/        # System Info (:apps:sysinfo)
│   └── calendar/       # Calendar (:apps:calendar)
├── docs/
│   └── APP_TEMPLATE.md # Blueprint padrão DRY para criação de novos apps Krillion
├── assets/
│   ├── Krillion.png    # Mascote original
│   └── icons/          # Ícones SVG dos apps para documentação
├── gradle/
│   └── libs.versions.toml
└── LICENSE             # GNU GPLv3
```

---

## Como compilar e testar

No Windows (PowerShell), aponte `JAVA_HOME` para o JBR do Android Studio (JDK 17/21):

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"

# Rodar todos os testes unitários do monorepo
.\gradlew.bat :core:common:testDebugUnitTest :apps:manager:testDebugUnitTest :apps:calculator:testDebugUnitTest :apps:notes:testDebugUnitTest :apps:tasks:testDebugUnitTest :apps:clock:testDebugUnitTest :apps:sysinfo:testDebugUnitTest :apps:calendar:testDebugUnitTest

# Compilar todos os APKs Debug
.\gradlew.bat :apps:manager:assembleDebug :apps:calculator:assembleDebug :apps:notes:assembleDebug :apps:tasks:assembleDebug :apps:clock:assembleDebug :apps:sysinfo:assembleDebug :apps:calendar:assembleDebug
```
