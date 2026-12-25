# Plano de Evolução Profissional (KrillionApps)

Roadmap mestre baseado na auditoria técnica de `v0.2.3`, dividido em 3 ondas sequenciais para elevar segurança, DRY, arquitetura, tamanho de APK, UX adaptativa e qualidade de testes nos 20 apps ativos.

## Métricas de Baseline (`v0.2.3`)

| Métrica | Baseline (`v0.2.3`) | Meta |
| :--- | :---: | :---: |
| Tamanho APK `cleaner` (`debug` vs `release` R8) | `19.395.575 B` (`debug`) | `< 6 MB` (`release` R8) |
| `testAllDebug` inclui `:core:designsystem:testDebugUnitTest` | `False` | `True` |
| `android:allowBackup="true"` nos 20 manifestos | `20` | `0` |
| `android:enableOnBackInvokedCallback="true"` | `0` | `20` |
| Senhas IMAP/SMTP em disco (`Email`) | Texto puro | Criptografadas (Keystore AES-256-GCM) |
| Hash de PIN (`Notes` e `Gallery`) | SHA-256 1 rodada | `PBKDF2WithHmacSHA256` (120.000 iterações) |
| `FLAG_SECURE` em cofre (`Gallery`) e notas bloqueadas (`Notes`) | `0` | Ativo |
| Escritas cruas `.writeText(` em repositórios | `2` (`Notes`) | `0` (`AtomicFileStore`) |
| Pasta legada morta `apps/contacts/` | `1.131` arquivos (`27` rastreados) | Removida |
| Linhas totais nos 20 `apps/*/build.gradle.kts` | `1.137` linhas | `< 450` linhas |
| `HttpURLConnection` manual duplicado | `22` ocorrências | Delegado para `KrillionHttpClient` |
| `ViewModel` classes nos 20 apps | `0` | `2+` (`Manager`, `Weather`) |
| Cache LRU de imagens compartilhado | `0` | `KrillionImageCache` em `:core:common` |
| Layout adaptativo (`NavigationRail` em telas largas) | `0` | `KrillionAdaptiveNavigationLayout` |
| `ModalBottomSheet` ergonômico (`KrillionModalSheet`) | `0` | Adotado em `Tasks`, `Calendar`, `Clock` |
| Testes unitários (`@Test` nos 20 apps) | `150` | `165+` |

## Checklist das Ondas

### Onda 1: Segurança, Higiene de Build, R8 e i18n
- [x] Criar `PROFESSIONAL_UPGRADE_PLAN.md` na raiz
- [x] Criar `KrillionPinCrypto.kt` (`PBKDF2WithHmacSHA256`, fallback legado SHA-256) e delegar `NotePinHasher` e `GalleryVaultCrypto`
- [x] Criar `KrillionSecretBox.kt` (Android Keystore AES-256-GCM, fallback plaintext legado) e integrar em `EmailRepository.kt`
- [x] Criar `KrillionSecurityTest.kt` em `:core:common`
- [x] Adicionar `KrillionSecureScreenEffect` (`FLAG_SECURE`) em `KrillionChrome.kt` e ativar em `GalleryApp.kt` (cofre) e `NoteEditorScreen.kt` (nota bloqueada)
- [x] Atualizar os 20 `AndroidManifest.xml` (`android:allowBackup="false"` e `android:enableOnBackInvokedCallback="true"`)
- [x] Migrar `.writeText(...)` em `NotesRepository.kt` e `NotesMarkdownVaultSync.kt` para `AtomicFileStore.writeTextAtomic`
- [x] Atualizar `gradle.properties` (`kotlin.daemon.jvmargs=-Xmx2048m`) e `build.gradle.kts` (`:core:designsystem:testDebugUnitTest` em `testAllDebug` + `assembleAllRelease`)
- [x] Remover pasta legada morta `apps/contacts/`
- [x] Localizar strings hardcoded restantes em `EmailApp`, `WeatherApp`, `AppManagerApp`, `ClockApp`, `LauncherApp` e `NotesApp` (EN e PT-BR)
- [x] Verificar `testAllDebug` e `:apps:cleaner:assembleRelease` (`BUILD SUCCESSFUL in 6m 11s`)

### Onda 2: DRY Estrutural e Arquitetura Limpa
- [x] Centralizar configuração comum de `com.android.application` e dependências base no `build.gradle.kts` raiz e enxugar os 20 `apps/*/build.gradle.kts`
- [x] Criar `KrillionHttpClient.kt` + `KrillionHttpClientTest.kt` em `:core:common` e delegar `GitHubUpdateChecker`, `OpenMeteoClient`, `MetNorwayClient` e `WeatherRiskClient`
- [x] Criar `rememberKrillionJsonBackupLaunchers` em `KrillionChrome.kt` e adotar em 6 apps (`weather`, `freezer`, `tasks`, `clock`, `email`, `notes`)
- [x] Criar `KrillionSemanticColors` (`LocalKrillionSemanticColors`) em `:core:designsystem/theme/` e aplicar em `TasksApp`, `AppManagerApp` e `WeatherApp`
- [x] Modularizar os 4 maiores monólitos: `LauncherApp`, `MusicApp`, `NotesApp` e `FilesApp`
- [x] Adicionar `lifecycle-viewmodel-compose` e criar `ManagerViewModel` e `WeatherViewModel`
- [x] Verificar `testAllDebug` da Onda 2 (`BUILD SUCCESSFUL in 1m 9s`)

### Onda 3: UI Adaptativa, Cache de Imagens, Bottom Sheets, A11y e Testes
- [x] Criar `KrillionAdaptiveNavigationLayout` (`NavigationBar` `< 600dp` / `NavigationRail` `>= 600dp`) e adotar em `manager`, `weather`, `notes`, `tasks`, `messages`, `email`, `files`, `music`
- [x] Criar `KrillionImageCache.kt` + `KrillionImageCacheTest.kt` em `:core:common` e adotar em `Gallery`, `Music` e `Notes`
- [x] Criar `KrillionModalSheet` em `KrillionDialogs.kt` e migrar editores densos em `TasksApp`, `CalendarApp` e `ClockApp`
- [x] Expandir `KrillionSkeletonHandoff` em `Manager` e `Cleaner`, remover 3 imports `horizontalScroll` não usados (`NotesApp`, `TasksApp`, `VideoApp`) e adicionar testes em `freezer`, `appmanager`, `cleaner`, `email` e `phone`
- [x] Verificação final completa: higiene, `testAllDebug assembleAllDebug :apps:cleaner:assembleRelease` (`BUILD SUCCESSFUL in 6m 42s`) e smoke test no emulador `krillion_api36` (8/8 apps via `.LauncherDark`, zero crashes)

## Resultados Medidos (Ondas 1, 2 e 3 concluídas)

| Métrica | Antes (`v0.2.3`) | Depois (local, pré-`v0.2.4`) |
| :--- | :---: | :---: |
| APK `cleaner` (`debug` vs `release` R8) | `19.395.575 B` (`debug`) | `1.557.183 B` (`1,48 MB`, R8) vs `19.428.576 B` (`debug`) = **-92,0%** |
| `testAllDebug` inclui `:core:designsystem:testDebugUnitTest` | `False` | `True` |
| `android:allowBackup="true"` nos 20 manifestos | `20` | `0` |
| `android:enableOnBackInvokedCallback="true"` | `0` | `20` |
| Senhas IMAP/SMTP em disco (`Email`) | Texto puro | Criptografadas (`KrillionSecretBox`, Keystore AES-256-GCM) |
| Hash de PIN (`Notes` e `Gallery`) | SHA-256 1 rodada | `PBKDF2WithHmacSHA256` (120.000 iterações) |
| `FLAG_SECURE` em cofre (`Gallery`) e notas bloqueadas (`Notes`) | `0` | Ativo (`KrillionSecureScreenEffect`) |
| Escritas cruas `.writeText(` em repositórios `Notes` | `2` | `0` (`AtomicFileStore`) |
| Pasta legada morta `apps/contacts/` | `1.131` arquivos | Removida |
| Linhas totais nos 20 `apps/*/build.gradle.kts` | `1.137` linhas | `304` linhas (**-73,3%**) |
| Clientes HTTP delegados para `KrillionHttpClient` | `0` | `4` arquivos (`GitHubUpdateChecker`, `OpenMeteoClient`, `MetNorwayClient`, `WeatherRiskClient`) |
| Backup JSON via `rememberKrillionJsonBackupLaunchers` | `0` | `6` apps (`weather`, `freezer`, `tasks`, `clock`, `email`, `notes`) |
| `ViewModel` classes nos apps | `0` | `2` (`ManagerViewModel`, `WeatherViewModel`) |
| Cache LRU de imagens compartilhado (`KrillionImageCache`) | `0` | `4` arquivos (`AlbumArtLoader`, `GalleryMediaLoader`, `NoteEditorScreen`, `NotePdfExporter`) |
| Layout adaptativo (`KrillionAdaptiveNavigationLayout`) | `0` | `8` apps (`manager`, `weather`, `notes`, `tasks`, `messages`, `email`, `files`, `music`) |
| Bottom sheets ergonômicos (`KrillionModalSheet`) | `0` | `3` apps (`Tasks`, `Calendar`, `Clock`) |
| Imports `horizontalScroll` não usados (`Notes`, `Tasks`, `Video`) | `3` | `0` |
| Testes unitários (`@Test`) | `150` (apps) | `165` (apps) + `22` (core) = **`187`** |
| Paridade EN / PT-BR (`strings.xml`) | Parcial | `0` divergências (`PARITY_ISSUES=0`) |
| Build & testes finais (`testAllDebug assembleAllDebug :apps:cleaner:assembleRelease`) | N/A | `BUILD SUCCESSFUL in 6m 42s` (`1.079` tarefas, `20` APKs debug) |
| Smoke test emulador `krillion_api36` (8 apps via `.LauncherDark`) | N/A | `8/8` `FOCUS_OK=True`, `CRASH_MATCHES=NONE` |
