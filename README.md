<div align="center">

<img src="assets/icons/manager.svg" alt="Krillion Manager" width="112" />

# KrillionApps

Pack de aplicativos Android **100% FOSS**, privados, modulares e sem telemetria sob licença **GNU GPLv3**.

Todos os apps compartilham o mesmo design system (**AMOLED preto puro** e **claro branco puro** com transição líquida Lua/Sol, ícones adaptativos dinâmicos, animação padrão de carregamento do camarão, tela dedicada de Configurações e suporte a **English (US)** e **Português (Brasil)**).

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
| <img src="assets/icons/manager.svg" alt="Krillion Manager" width="44" /> | **Krillion Manager** | `v0.1.0` | Hub central do pack: catálogo de apps, versões instaladas e atualizações via GitHub Releases. | [Ver README](apps/manager/README.md) |
| <img src="assets/icons/calculator.svg" alt="Calculator" width="44" /> | **Calculator** | `v0.1.0` | Calculadora científica, gráficos interativos e solucionador simbólico/numérico 100% offline. | [Ver README](apps/calculator/README.md) |

---

<details>
<summary><strong>Roadmap — próximos apps planejados do pack (17)</strong></summary>

| Categoria | Apps |
| :--- | :--- |
| **Mídia** | Music *(codecs custom)*, Video, Gallery, Camera, Notes |
| **Comunicação** | Messages, Phone, Calendar, Clock, Contacts, Email |
| **Sistema** | Files, App Freezer, App Manager *(estilo Canta)*, System Info |
| **Utilitários** | Tasks *(com widgets)*, Weather *(Open-Meteo)* |

</details>

---

## Estrutura do Monorepo

```text
KrillionApps/
├── core/
│   ├── common/         # Preferências locais (DataStore + sync cache), ThemeMode, AppLanguage e LauncherIconSwitcher
│   └── designsystem/   # Tema AMOLED/Branco, transição líquida, KrillionActivity, KrillionChrome e KrillionLoadingSpinner
├── apps/
│   ├── manager/        # Krillion Manager (:apps:manager)
│   └── calculator/     # Calculator (:apps:calculator)
├── assets/
│   ├── Krillion.png    # Mascote original
│   └── icons/          # Ícones SVG dos apps para documentação
├── gradle/
│   └── libs.versions.toml
└── LICENSE             # GNU GPLv3
```

---

## Como compilar

No Windows (PowerShell), aponte `JAVA_HOME` para um JDK 17 ou 21 (como o JBR do Android Studio):

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"

# Compilar Manager e Calculator
.\gradlew.bat :apps:manager:assembleDebug :apps:calculator:assembleDebug

# Rodar testes unitários da Calculadora
.\gradlew.bat :apps:calculator:testDebugUnitTest
```
