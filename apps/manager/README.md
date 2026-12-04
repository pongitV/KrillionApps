<div align="center">

<img src="../../assets/icons/manager.svg" alt="Krillion Manager" width="88" />

# Krillion Manager

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Gerenciador da suíte Krillion para acompanhar versões instaladas, baixar releases do GitHub e manter backups locais de APKs.

</div>

- **Pacote:** `com.krillion.manager`
- **Versão:** `0.1.0`
- **Permissões:** `INTERNET` (sob demanda) e `REQUEST_INSTALL_PACKAGES`
- **Backup / Exportação:** Cópias locais de APKs instalados (`filesDir/backups/`) e exportação/instalação via SAF

## Recursos
- **Catálogo (19 apps):** filtros por categoria, status de instalação e indicador de atualização disponível.
- **Instalador interno:** download direto das Releases do GitHub com barra de progresso, verificação SHA-256 e `FileProvider`.
- **Manutenção de APKs:** backup individual ou em lote (sem root), restauração rápida, instalação de `.apk` local via SAF e limpeza de cache.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:manager:testDebugUnitTest :apps:manager:assembleDebug
adb install -r "apps\manager\build\outputs\apk\debug\manager-debug.apk"
```
