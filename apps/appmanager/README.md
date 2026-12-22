<div align="center">

<img src="../../assets/icons/appmanager.svg" alt="Krillion App Manager" width="88" />

# Krillion App Manager

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Inspetor profundo de pacotes, scanner offline de rastreadores e ferramenta de debloat estilo Canta para Android.

</div>

- **Pacote:** `com.krillion.appmanager`
- **Versão:** `0.1.0`
- **Permissões:** `QUERY_ALL_PACKAGES` (zero acesso à rede)
- **Backup / Exportação:** Exportação de APK e scripts `.sh` via SAF, mais auditoria em Markdown para **Notes**

## Recursos
- **Inspetor Completo e Barra Unificada:** lista pacotes de usuário e sistema com **ícones reais em cache**, linha única de dropdown para ordenação (`Nome`, `Tamanho`, `Atualizado`, `Rastreadores`) e filtros editáveis (`type:user`, `debloat:recommended`, `trackers:true`, `size_mb:>50`), busca flutuante, selos `KrillionBadge`, permissões, componentes exportados e SHA-256.
- **Debloat estilo Canta e Scanner de SDKs:** base offline de classificação segura (`Recomendado`, `Avançado`, `Avançado+`, `Crítico`) e detecção automática de assinaturas de telemetria/anúncios.
- **Scripts ADB / Shizuku / Root:** dropdown de ação (`pm uninstall`, `cmd package install-existing`, `disable`, `enable`) em lote e execução direta via `su` quando disponível.

## Referência Ideal e Comparativo
- **Referência:** MuntashirAkon App Manager + Canta
- **Já atendido:** ícones reais dos apps, barra unificada de ordem/filtro, scanner offline de rastreadores, níveis de debloat estilo Canta, inspetor de pacotes e gerador de scripts ADB/Shizuku/Root.
- **Próximos marcos ideais:** execução direta via Binder IPC do Shizuku (sem copiar e colar), extrator e assinador de APKs/split-APKs, firewall/AppOps e bloqueador de componentes por app, além de diff de permissões/assinatura em updates.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:appmanager:testDebugUnitTest :apps:appmanager:assembleDebug
adb install -r "apks\debug\krillion-appmanager-debug.apk"
```
