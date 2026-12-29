# Arquitetura do Monorepo KrillionApps

Mapa técnico centralizado da suíte com 24 aplicativos Android independentes, compartilhando `:core:common` e `:core:designsystem` sobre AGP 9.1.0 (Kotlin embutido) e Jetpack Compose.

## 1. Estrutura de Alto Nível

```text
KrillionApps/
├── .agents/skills/            # Regras de UI, acessibilidade, performance e DRY
├── .github/workflows/         # ci.yml (testes) e release-apks.yml (publicação)
├── apps/                      # 24 módulos Android independentes (:apps:<nome>)
├── assets/                    # Logo principal e ícones SVG em assets/icons/
├── core/
│   ├── common/                # Infraestrutura Android/Kotlin pura compartilhada
│   └── designsystem/          # Tema AMOLED/Claro, componentes e animações Compose
├── docs/
│   ├── ARCHITECTURE.md        # Este documento
│   ├── APP_TEMPLATE.md        # Guia para novos módulos
│   ├── ROADMAP.md             # Evolução dos 24 apps
│   └── plans/                 # Histórico dos planos executados
├── gradle/                    # Version catalog (libs.versions.toml) e wrapper
├── tools/
│   ├── check-hygiene.ps1      # Gate de qualidade (imports, strings, manifestos, links)
│   ├── publish-release.ps1    # Publicação direta de APKs no GitHub Releases
│   └── krillion-emulator/     # Emulador local (CLI + GUI WPF)
├── build.gradle.kts           # Convenção centralizada AGP, R8, assinatura e tarefas raiz
├── gradle.properties          # Cache de build, paralelismo e heap do daemon Kotlin
└── settings.gradle.kts        # Inclusão de módulos
```

## 2. Catálogo de `:core:common`

Pacote base: `com.krillion.core.common`.

| Arquivo | Responsabilidade |
| :--- | :--- |
| `AtomicFileStore.kt` | Escrita atômica em disco via arquivo temporário + rename |
| `KrillionJson.kt` | Parser/serializer JSON puro em Kotlin (zero dependência externa) |
| `KrillionPinCrypto.kt` | Hash de PIN com `PBKDF2WithHmacSHA256` (120k iterações) e fallback legado SHA-256 |
| `KrillionSecretBox.kt` | Criptografia em repouso via Android Keystore (`AES/GCM/NoPadding`) com passthrough legado |
| `KrillionHttpClient.kt` | Cliente HTTP com timeouts, retry e backoff exponencial cooperativo |
| `KrillionImageCache.kt` | Cache LRU em memória e cálculo de `inSampleSize` (com `decodeSampledFile` sem cache) |
| `KrillionQrEncoder.kt` | Geração offline de códigos QR |
| `KrillionFormatters.kt` | Formatação consistente de bytes, durações e números |
| `KrillionShareHelper.kt` | Compartilhamento `ACTION_SEND` entre apps Krillion |
| `KrillionViewPreferences.kt` | Persistência de preferências de grade, ordenação e aba |
| `CustomFilterModels.kt` | Modelo e codec JSON dos filtros editáveis compartilhados |
| `ThemePreferencesRepository.kt` | Preferências de tema (escuro AMOLED, claro, cor dinâmica, idioma) |
| `LauncherIconSwitcher.kt` | Alternância entre aliases `.LauncherDark` e `.LauncherLight` |
| `AppLanguage.kt` / `ThemeMode.kt` | Enums base de idioma e tema |
| `backup/KrillionSuiteBackupContract.kt` | Contrato IPC local para backup universal entre Manager e apps |
| `backup/KrillionSuiteBackupArchive.kt` | Codec ZIP e criptografia opcional `KRB1` AES-256-GCM (PBKDF2) |
| `backup/KrillionSuiteBackupProvider.kt` | ContentProvider local verificado por assinatura digital |

## 3. Catálogo de `:core:designsystem`

Pacote base: `com.krillion.core.designsystem`.

| Módulo / Arquivo | Responsabilidade |
| :--- | :--- |
| `app/KrillionActivity.kt` | Activity base com splash animado, `KrillionWaterThemeHost` e `ACTION_SEND` |
| `theme/Color.kt` / `Theme.kt` | Paletas AMOLED/Light e `LocalKrillionSemanticColors` |
| `theme/WaterThemeTransition.kt` | Transição líquida entre temas claro e escuro |
| `locale/AppLocale.kt` | Helpers bilíngues (`appString`, `LocalAppResources`) |
| `components/KrillionChrome.kt` | `KrillionTopAppBar`, `KrillionSettingsScreen`, `KrillionSecureScreenEffect` e `rememberKrillionJsonBackupLaunchers` |
| `components/KrillionDialogs.kt` | `KrillionConfirmDialog`, `KrillionBackupSection` e `KrillionModalSheet` |
| `components/KrillionNavigation.kt` | `KrillionNavItem`, `KrillionGlideNavigationBar`, `KrillionAdaptiveNavigationLayout` e `KrillionGlideTabRow` |
| `components/KrillionSwitches.kt` | `KrillionSwitch` e `KrillionLiquidToggleIcon` |
| `components/KrillionButtons.kt` | `KrillionHoldToConfirmButton`, `krillionMagneticPress`, `KrillionMagneticSurface` e `KrillionProgressButton` |
| `components/KrillionSkeleton.kt` | `KrillionSkeletonBox` e `KrillionSkeletonHandoff` |
| `components/KrillionMenus.kt` | `KrillionOriginMenu`, `krillionScrollVelocityTilt` e `krillionDragVelocityTilt` |
| `components/KrillionMotionMath.kt` | `rememberReducedMotion` e matemática pura das animações |
| `components/KrillionSearchOverlay.kt` | Busca expansível (`KrillionExpandableSearchFab`, `KrillionSearchDialog`) |
| `components/KrillionEditableFilters.kt` | Barra de filtros editáveis |
| `components/KrillionStandardComponents.kt` | Badges, inputs numéricos, cards de permissão, `KrillionBackToHomeHandler` e `krillionCanvasSemantics` |
| `components/KrillionComponents.kt` | Tokens, `KrillionGridSortDialog` e helpers visuais |
| `components/KrillionAppIcon.kt` / `KrillionLoadingSpinner.kt` / `KrillionQrCode.kt` / `KrillionDropdownSelector.kt` | Ícones de app, spinner camarão, renderizador QR e dropdown |

## 4. Padrão Interno de Cada App

```text
apps/<app>/src/main/java/com/krillion/<app>/
├── MainActivity.kt         # Herda KrillionActivity() e conecta ViewModel/estado ao shell Compose
├── <App>ViewModel.kt       # AndroidViewModel + StateFlow para apps com I/O e estado persistente
├── <App>App.kt             # Shell principal (Scaffold + navegação adaptativa + Settings)
├── model/                  # Modelos puros, Engines de domínio e JsonCodecs (testáveis em JVM)
├── data/                   # Repositórios, bridges do SO, clientes HTTP e SAF
└── ui/                     # Telas por aba, diálogos, sheets, editores e canvas
```

Pastas opcionais conforme domínio: `service/`, `receiver/`, `widget/`, `dsp/`, `nativeaudio/`, `lan/`, `alarm/`, `editor/`.

## 5. Convenção de Versionamento

- **Atualização da suíte completa (20 apps):** `x.x.x` (ex.: `0.2.3` -> `0.2.4`).
- **Atualização individual de um app:** `x.x.x-NOMEAPPY`, com `Y` começando em `1` (ex.: `0.2.1-WEATHER1`, `0.2.1-MANAGER1`).

## 6. Comandos Principais

```powershell
# Verificação de higiene (imports duplicados, strings EN/PT-BR, manifestos, links)
powershell -ExecutionPolicy Bypass -File .\tools\check-hygiene.ps1

# Testes unitários de toda a suíte (:core:common + :core:designsystem + 20 apps)
$env:JAVA_HOME = "D:\Android Studio stuff\android studio\jbr"
./gradlew testAllDebug --no-daemon --max-workers=2

# Build de todos os APKs Debug (coletados em apks/debug/)
./gradlew assembleAllDebug --no-daemon --max-workers=2

# Build de todos os APKs Release com R8 (coletados em apks/release/)
./gradlew assembleAllRelease --no-daemon --max-workers=2
```

Assinatura de release: defina `KRILLION_KEYSTORE_PATH`, `KRILLION_KEYSTORE_PASSWORD`, `KRILLION_KEY_ALIAS` e `KRILLION_KEY_PASSWORD` no ambiente; na ausência, o build usa fallback `debug` para manter atualizações compatíveis.
