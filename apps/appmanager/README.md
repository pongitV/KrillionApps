<div align="center">

<img src="../../assets/icons/appmanager.svg" alt="Krillion App Manager" width="88" />

# Krillion App Manager

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Inspetor profundo de pacotes em tela cheia com aba AppOps, scanner offline de rastreadores e debloat Canta/UAD-NG do GitHub.

</div>

- **Pacote:** `com.krillion.appmanager`
- **Versão:** `0.1.1.Y`
- **Permissões:** `QUERY_ALL_PACKAGES` e `INTERNET` (sob demanda para atualizar a lista Canta/UAD-NG do GitHub)
- **Backup / Exportação:** Exportação de APK e auditoria em Markdown para **Notes**

## Recursos
- **Inspetor em Tela Cheia:** ao tocar em um app, abre detalhes completos com abas deslizáveis (`Overview` e permissões), componentes exportados, SHA-256 e controle de permissões estilo AppOps.
- **Aba AppOps:** substitui a antiga aba de scripts, agrupando pacotes pela permissão completa para consultar e alternar quem usa cada permissão.
- **Debloat Canta / UAD-NG:** sincroniza a lista categorizada do GitHub com **ícones reais dos apps** e **badges coloridos por recomendação** (`Recommended`, `Advanced`, `Expert`, `Unsafe`).
- **Snapshot/Diff e Rastreadores:** comparação de versões e permissões, scanner offline de SDKs de telemetria/anúncios, grade editável e filtros em dropdown.

## Referência Ideal e Comparativo
- **Referência:** MuntashirAkon App Manager + Canta
- **Já atendido:** aba AppOps agrupada por permissão, debloat Canta/UAD-NG do GitHub com ícones e badges coloridos, inspetor em tela cheia com abas deslizáveis, scanner offline de rastreadores e snapshot/diff.
- **Próximos marcos ideais:** execução direta via Binder IPC do Shizuku, extrator e assinador de split-APKs e firewall por app.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:appmanager:testDebugUnitTest :apps:appmanager:assembleDebug
adb install -r "apks\debug\krillion-appmanager-debug.apk"
```
