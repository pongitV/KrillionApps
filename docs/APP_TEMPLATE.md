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
    │   │   ├── <Nome>App.kt            # Shell Compose + Scaffold + Settings
    │   │   ├── model/                  # Modelos puros, Engine de domínio e JsonCodec
    │   │   ├── data/                   # Repository offline (AtomicFileStore / DataStore)
    │   │   └── ui/                     # Telas, canvas e componentes específicos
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

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.<nome>"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.krillion.<nome>"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":core:designsystem"))
    implementation(project(":core:common"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.datastore.preferences)

    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
}
```

---

## 4. `AndroidManifest.xml` e Ícones Adaptativos com Tema + Monocromático

1. Manter **zero permissões** de rede ou telemetria para apps offline.
2. Declarar `MainActivity` com `exported="false"` (ou `exported="true"` + `launchMode="singleTop"` caso receba `ACTION_SEND` `text/plain`).
3. Deixar `MAIN`/`LAUNCHER` **apenas** nos dois `<activity-alias>` `.LauncherDark` (`enabled="true"`) e `.LauncherLight` (`enabled="false"`).
4. Todos os arquivos em `mipmap-anydpi-v26/` devem incluir `<monochrome android:drawable="@drawable/ic_launcher_monochrome" />` com silhueta pura `#000000` (olhos vazados via `evenOdd`) para suportar os **Ícones com Tema** do Android 13+.

---

## 5. Integração Obrigatória com o Core Compartilhado

- Herdar `KrillionActivity()` (splash animado com camarão na cor do tema, cache síncrono dark/light, `LauncherIconSwitcher`, `KrillionWaterThemeHost`, recepção de `ACTION_SEND`).
- Elevar estados `rememberSaveable` acima de `hostContent { ... }` para manter sincronizadas as duas camadas da transição líquida Lua/Sol.
- Usar `KrillionTopAppBar`, `KrillionSettingsScreen`, `KrillionEmptyState`, `KrillionConfirmDialog` e `KrillionBackupSection`.
- Usar `AtomicFileStore` para persistência JSON local segura e `KrillionShareHelper` para compartilhar conteúdo em Markdown com outros apps Krillion (ex.: Notes e Tasks).

---

## 6. Build Centralizado de APKs

- O `build.gradle.kts` da raiz registra `copyDebugApkToRoot` para todo módulo `com.android.application`: após `:apps:<nome>:assembleDebug`, o APK é copiado para `apks/debug/krillion-<nome>-debug.apk`.
- Use `.\gradlew.bat assembleAllDebug` para gerar todos os APKs Debug na raiz e `.\gradlew.bat testAllDebug` para rodar todos os testes unitários (`:core:common` + todos os apps).
