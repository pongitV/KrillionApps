<div align="center">

<img src="../../assets/icons/launcher.svg" alt="Krillion Launcher" width="88" />

# Krillion Launcher

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Tela inicial Android local e personalizável combinando **Nova Launcher**, **Smart Launcher 5** e recursos inspirados no **Lawnchair**, com wallpaper real e zero telemetria.

</div>

- **Pacote:** `com.krillion.launcher`
- **Versão:** `0.1.1.A5`
- **Permissões:** `QUERY_ALL_PACKAGES`, `REQUEST_DELETE_PACKAGES` e `EXPAND_STATUS_BAR` (zero acesso à rede)
- **Backup / Exportação:** Exportação e importação completa do layout em `.json` centralizadas em `KrillionSettingsScreen`

## Recursos
- **Tela Inicial Real (`HOME`) e Grade Customizável:** solicita o papel de launcher padrão, exibe o wallpaper real do sistema (transparente), suporta modo livre milimétrico ou grade customizável (`2..10` colunas x `3..12` linhas), alinhamento opcional, arrastar e soltar entre páginas e trava do desktop.
- **Widgets Nativos do Android:** hospedagem real via `AppWidgetHost` (relógio embutido removido). Ao segurar um widget, abre opções para **configurar nativamente** no app de origem, **redimensionar na tela** com alças nas 4 bordas ou **remover**.
- **Gaveta Animada e Ordem Customizável:** abertura deslizante suave, nomes de alto contraste no tema escuro AMOLED, **sugestões de apps mais usados** (estilo Lawnchair), categorias automáticas editáveis (Smart Launcher 5), modo de reordenação manual e busca universal com cálculo inline.
- **Pastas 2x2 e Dock Multi-linha (Lawnchair + Nova):** prévia visual 2x2 com mini-ícones reais nas pastas, Dock customizável com **1 ou 2 linhas** e fundo translúcido opcional, formatos de ícone (`Circle`, `Squircle`, `Rounded Square`, `Teardrop`), renomeação, ocultação e gestos.

## Referência Ideal e Comparativo
- **Referência:** Nova Launcher + Smart Launcher 5 + Lawnchair
- **Já atendido:** wallpaper real e papel `HOME`, grade custom drag-and-drop com troca de página, widgets nativos com configuração e redimensionamento na tela, gaveta animada com sugestões e ordem custom, pastas 2x2, dock multi-linha e busca com matemática inline.
- **Próximos marcos ideais:** suporte a pacotes de ícones externos e backup automático agendado.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:launcher:testDebugUnitTest :apps:launcher:assembleDebug
adb install -r "apks\debug\krillion-launcher-debug.apk"
```
