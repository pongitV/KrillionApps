# KrillionApps

Pack de aplicativos Android **100% FOSS** sob licença **GNU GPLv3**, construído em **Kotlin + Jetpack Compose + Material 3**, com tema **AMOLED preto puro** e **claro branco puro**, transição líquida Lua/Sol de 2s e suporte a **English (US)** (padrão) e **Português (Brasil)**.

## Estrutura do Monorepo

```text
KrillionApps/
├── core/
│   ├── common/         # Preferências locais (DataStore), ThemeMode e AppLanguage
│   └── designsystem/   # Tema Material 3 (AMOLED/Branco), transição líquida 2s, locale e componentes base
├── apps/
│   └── manager/        # Krillion Manager: catálogo do pack, versões instaladas e updates via GitHub
├── gradle/
│   └── libs.versions.toml
├── assets/
│   └── Krillion.png    # Mascote original
└── LICENSE             # GNU GPLv3
```

## Como compilar o APK do Krillion Manager

No Windows (PowerShell), aponte `JAVA_HOME` para um JDK 17 ou 21 (por exemplo, o JBR do Android Studio) e execute:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:manager:assembleDebug
```

APK gerado:

```text
apps\manager\build\outputs\apk\debug\manager-debug.apk
```

Para instalar no emulador ou dispositivo via ADB:

```powershell
adb install -r "apps\manager\build\outputs\apk\debug\manager-debug.apk"
```
