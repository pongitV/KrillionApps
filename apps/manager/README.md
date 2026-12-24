<div align="center">

<img src="../../assets/icons/manager.svg" alt="Krillion Manager" width="88" />

# Krillion Manager

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Gerenciador da suíte Krillion para acompanhar versões instaladas, baixar releases do GitHub e manter backups locais de APKs.

</div>

- **Pacote:** `com.krillion.manager`
- **Versão:** `0.2.1-MANAGER1`
- **Permissões:** `INTERNET` (sob demanda), `REQUEST_INSTALL_PACKAGES` e `POST_NOTIFICATIONS`
- **Backup / Exportação:** Cópias locais de APKs instalados (`filesDir/backups/`) e exportação/instalação via SAF

## Recursos
- **Catálogo (20 apps) e Filtros Editáveis:** lista simplificada sem categorias legadas, filtros por dropdown (`status:installed`, `status:not_installed`, `status:updates` ou ids dos apps), busca flutuante e detalhes com hash SHA-256 do APK instalado.
- **Instalador interno:** consulta até 300 Releases do GitHub, reconhece versões individuais `x.x.x-NOMEAPPY` (e legado `v0.1.1.A`..`Z`, depois `A1`, `A2`, ...), baixa com barra de progresso, verifica SHA-256 e instala via `FileProvider`.
- **Checagem diária e Manutenção:** verificação em segundo plano via `JobScheduler`, limpeza automática ou manual de APKs baixados, backup individual ou em lote (sem root), retenção de backups e restauração rápida via SAF.

## Referência Ideal e Comparativo
- **Referência:** Obtainium + F-Droid + Neo Backup
- **Já atendido:** catálogo de 20 apps sem categorias, até 300 Releases GitHub, suporte a releases individuais `x.x.x-NOMEAPPY` e hotfixes `A1`/`A2`, checagem diária `JobScheduler`, instalador SHA-256, limpeza automática de APKs e retenção de backups.
- **Próximos marcos ideais:** instalação de split-APKs (`APKS`/`XAPK`), backups agendados automaticamente e suporte a feeds de repositórios customizados.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:manager:testDebugUnitTest :apps:manager:assembleDebug
adb install -r "apks\debug\krillion-manager-debug.apk"
```
