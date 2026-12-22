<div align="center">

<img src="../../assets/icons/freezer.svg" alt="Krillion App Freezer" width="88" />

# Krillion App Freezer

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Congelador offline de aplicativos estilo Hail com ícones reais, grupos editáveis por tag, lista branca de proteção e modos Disable, Suspend e Hide.

</div>

- **Pacote:** `com.krillion.freezer`
- **Versão:** `0.1.0`
- **Permissões:** `QUERY_ALL_PACKAGES` (zero acesso à rede)
- **Backup / Exportação:** Backup JSON de grupos e regras via SAF, scripts `.sh` e relatório em Markdown para **Notes**

## Recursos
- **Modos de Restrição:** escolha entre `Disable` (`pm disable-user`), `Suspend` (`cmd package suspend`) e `Hide` (`pm hide`), com suporte a execução direta via Root (`su`) ou scripts prontos para ADB/Shizuku.
- **Lista com Ícones Reais e Badges:** visualização com ícones instalados em cache (`KrillionAppIcon`), destaque visual `Frozen` via `KrillionBadge`, busca por FAB flutuante e folga inferior para rolagem limpa.
- **Grupos Editáveis e Lotes:** crie, edite, reordene ou apague grupos por tag (`group:social`, `state:frozen`, `type:user`) em dropdown com congelamento e descongelamento em lote.
- **Lista Branca e Política:** proteção automática para pacotes essenciais do sistema, regras configuráveis para tela desligada e backup completo da configuração.

## Referência Ideal e Comparativo
- **Referência:** Hail + Ice Box
- **Já atendido:** ícones reais dos apps, grupos editáveis por regra/tag, congelamento/descongelamento em lote, whitelist de proteção, modos `Disable`/`Suspend`/`Hide`, execução via Root e scripts ADB/Shizuku.
- **Próximos marcos ideais:** execução nativa via Shizuku/Dhizuku/Device Owner sem root, atalhos na tela inicial para descongelar e abrir com 1 toque e timer automático de recongelamento após tela desligada via Accessibility/UsageStats.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:freezer:testDebugUnitTest :apps:freezer:assembleDebug
adb install -r "apks\debug\krillion-freezer-debug.apk"
```
