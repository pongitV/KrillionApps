<div align="center">

<img src="../../assets/icons/freezer.svg" alt="Krillion App Freezer" width="88" />

# Krillion App Freezer

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Congelador offline de aplicativos estilo Hail com abas `Unfrozen`, `Frozen` e `Policy`, ícones reais, lista branca de proteção e modos Disable, Suspend e Hide.

</div>

- **Pacote:** `com.krillion.freezer`
- **Versão:** `0.2.0`
- **Permissões:** `QUERY_ALL_PACKAGES` (zero acesso à rede)
- **Backup / Exportação:** Backup JSON de regras e lista branca via SAF, scripts `.sh` e relatório em Markdown para **Notes**

## Recursos
- **Abas Simplificadas:** organização direta em `Unfrozen`, `Frozen` e `Policy`, sem criação de grupos extras.
- **Modos de Restrição:** escolha entre `Disable` (`pm disable-user`), `Suspend` (`cmd package suspend`) e `Hide` (`pm hide`), com suporte a execução direta via Root (`su`) ou scripts prontos para ADB/Shizuku.
- **Lista com Ícones Reais e Grade Editável:** ícones instalados em cache (`KrillionAppIcon`), destaque visual `Frozen` via `KrillionBadge`, busca por FAB flutuante e grade/ordenação customizáveis.
- **Lista Branca e Política:** proteção automática para pacotes essenciais do sistema e tempo de auto-freeze totalmente customizável por campo numérico direto (`KrillionDirectNumberInput`).

## Referência Ideal e Comparativo
- **Referência:** Hail + Ice Box
- **Já atendido:** abas `Unfrozen`/`Frozen`/`Policy`, auto-freeze customizável, ícones reais, whitelist de proteção, modos `Disable`/`Suspend`/`Hide`, execução via Root e scripts ADB/Shizuku.
- **Próximos marcos ideais:** execução nativa via Shizuku/Dhizuku/Device Owner sem root e timer automático de recongelamento após tela desligada via Accessibility/UsageStats.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:freezer:testDebugUnitTest :apps:freezer:assembleDebug
adb install -r "apks\debug\krillion-freezer-debug.apk"
```
