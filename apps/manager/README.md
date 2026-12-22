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
- **Catálogo (19 apps) com Filtros Editáveis:** filtros por dropdown (`status:installed`, `status:updates`, `cat:*` ou termo livre), busca flutuante e detalhes com hash SHA-256 do APK instalado.
- **Instalador interno:** download direto das Releases do GitHub com barra de progresso, verificação SHA-256 e `FileProvider`.
- **Manutenção de APKs:** backup individual ou em lote (sem root), restauração rápida, instalação de `.apk` local via SAF e limpeza de cache.

## Referência Ideal e Comparativo
- **Referência:** Obtainium + F-Droid + Neo Backup
- **Já atendido:** verificador de updates via GitHub Releases, instalador de APK com SHA-256 e catálogo local de backups de APK.
- **Próximos marcos ideais:** notificações de atualização em segundo plano, instalação de split-APKs (`APKS`/`XAPK`), backups agendados automaticamente e suporte a feeds de repositórios customizados.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:manager:testDebugUnitTest :apps:manager:assembleDebug
adb install -r "apks\debug\krillion-manager-debug.apk"
```
