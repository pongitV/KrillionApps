# Template Padrão de Aplicativo Krillion (`docs/APP_TEMPLATE.md`)

Este guia define a arquitetura e os padrões obrigatórios para criar novos aplicativos no monorepo **KrillionApps**, mantendo consistência visual, princípio DRY, zero telemetria e interoperabilidade local.

---

## 1. Convenções de Idioma e Documentação
- **Identificadores em código** (pacotes, classes, funções, enums, variáveis): **Inglês (`en-US`)**.
- **Comentários e KDoc** (`//`, `/** ... */`): **Português (`pt-BR`)**.
- **Strings de UI**: obrigatoriamente bilíngues em `res/values/strings.xml` (`en-US`) e `res/values-pt-rBR/strings.xml` (`pt-BR`).
- **Documentação**: cada módulo possui `apps/<nome>/README.md`, ícone em `assets/icons/<nome>.svg` e entrada no [README principal](../README.md).

---

## 2. Estrutura de Módulo

```text
apps/<nome>/
├── build.gradle.kts
├── proguard-rules.pro
├── README.md
└── src/
    ├── main/
    │   ├── AndroidManifest.xml
    │   ├── java/com/krillion/<nome>/
    │   │   ├── MainActivity.kt         # Herda KrillionActivity()
    │   │   ├── <Nome>ViewModel.kt      # AndroidViewModel + StateFlow (quando houver estado/IO)
    │   │   ├── model/                  # Modelos puros, Engine de domínio e JsonCodec
    │   │   ├── data/                   # Repository offline (AtomicFileStore / DataStore)
    │   │   └── ui/                     # <Nome>App.kt, telas por aba, diálogos/sheets e canvas
    │   └── res/
    │       ├── drawable/
    │       │   ├── ic_launcher_foreground.xml
    │       │   ├── ic_launcher_foreground_badged.xml
    │       │   ├── ic_launcher_foreground_light.xml
    │       │   ├── ic_launcher_foreground_light_badged.xml
    │       │   └── ic_launcher_monochrome.xml
    │       ├── mipmap-anydpi-v26/
    │       │   ├── ic_launcher_dark.xml
    │       │   ├── ic_launcher_dark_round.xml
    │       │   ├── ic_launcher_light.xml
    │       │   └── ic_launcher_light_round.xml
    │       ├── values/strings.xml
    │       └── values-pt-rBR/strings.xml
    └── test/java/com/krillion/<nome>/  # Testes unitários JUnit4 da engine/codec
```

---

## 3. Gradle (`build.gradle.kts`) - AGP 9.1.0 Built-in Kotlin

> **Importante:** Nunca aplicar `org.jetbrains.kotlin.android` (o AGP 9 já embute Kotlin).

O `build.gradle.kts` da raiz aplica automaticamente `compileSdk`, `minSdk`, `targetSdk`, `buildTypes` (com R8 no `release`), `compose`, `buildConfig`, `compileOptions` (Java 17) e as dependências base (`:core:common`, `:core:designsystem`, Compose, Lifecycle, DataStore e JUnit) para todo módulo `com.android.application`.

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.<nome>"

    defaultConfig {
        applicationId = "com.krillion.<nome>"
        versionCode = 1
        versionName = "0.2.4"
    }
}
```

---

## 4. `AndroidManifest.xml` e Ícones Adaptativos com Tema + Monocromático

1. Manter **zero permissões** de rede ou telemetria para apps offline.
2. Declarar `android:allowBackup="false"` e `android:enableOnBackInvokedCallback="true"` em `<application>`.
3. Declarar `MainActivity` com `exported="false"` (ou `exported="true"` + `launchMode="singleTop"` caso receba `ACTION_SEND` `text/plain`).
4. Deixar `MAIN`/`LAUNCHER` **apenas** nos dois `<activity-alias>` `.LauncherDark` (`enabled="true"`) e `.LauncherLight` (`enabled="false"`).
5. Todos os arquivos em `mipmap-anydpi-v26/` devem incluir `<monochrome android:drawable="@drawable/ic_launcher_monochrome" />` com silhueta pura `#000000` (olhos vazados via `evenOdd`) para suportar os **Ícones com Tema** do Android 13+.

---

## 5. Integração Obrigatória com o Core Compartilhado

- Herdar `KrillionActivity()` (splash animado com camarão na cor do tema, cache síncrono dark/light, `LauncherIconSwitcher`, `KrillionWaterThemeHost`, recepção de `ACTION_SEND`).
- Elevar estados `rememberSaveable` acima de `hostContent { ... }` para manter sincronizadas as duas camadas da transição líquida Lua/Sol.
- Usar `KrillionTopAppBar`, `KrillionSettingsScreen`, `KrillionEmptyState`, `KrillionConfirmDialog`, `KrillionBackupSection`, `KrillionAdaptiveNavigationLayout`, `KrillionModalSheet` e `rememberKrillionJsonBackupLaunchers`.
- Usar `AtomicFileStore` para persistência JSON local segura, `KrillionImageCache` para bitmaps/LRU e `KrillionShareHelper` para compartilhar conteúdo em Markdown com outros apps Krillion (ex.: Notes e Tasks).

---

## 6. Build Centralizado de APKs

- O `build.gradle.kts` da raiz registra `copyDebugApkToRoot` para todo módulo `com.android.application`: após `:apps:<nome>:assembleDebug`, o APK é copiado para `apks/debug/krillion-<nome>-debug.apk`.
- Use `.\gradlew.bat assembleAllDebug` para gerar todos os APKs Debug na raiz e `.\gradlew.bat testAllDebug` para rodar todos os testes unitários (`:core:common` + todos os apps).

## 7. Integração de um app novo

- Registre o identificador em `tools/active-apps.txt` e no `KrillionAppCatalog`. Inclua os textos em inglês e em português do Brasil.
- Use `KrillionAppScaffold` para telas com abas. Preserve o estado de cada aba e teste a ordem do botão Voltar. Em telas com conteúdo rolável, mantenha os controles acessíveis com fonte grande.
- Use `KrillionPreferenceRow` e `KrillionSwitchRow` dentro de `KrillionSettingsScreen` para incluir as opções na busca. Prefira uma ação acessível por linha, com alvo de toque de pelo menos 48 dp.
- Para ações irreversíveis, mostre uma única confirmação com o efeito explicado. Para ações reversíveis, ofereça desfazer. Preserve os dados anteriores se a escrita falhar.
- Use `KrillionWidgetProvider` para renderização assíncrona de widgets. Exclua dados protegidos também das prévias e dos resultados de busca.
- Siga o [roteiro de validação](QUALIDADE.md) antes de distribuir.
