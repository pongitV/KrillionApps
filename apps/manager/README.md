# Krillion Manager

Hub central do ecossistema **KrillionApps** para acompanhar os aplicativos do pack, verificar versões instaladas no dispositivo e consultar releases no GitHub.

- **Pacote:** `com.krillion.manager`
- **Versão atual:** `0.1.0`
- **Licença:** GNU GPLv3
- **Idiomas:** English (US) *(padrão)* e Português (Brasil)

## Funcionalidades

- **Catálogo completo do pack (19 apps):** agrupamento por categoria (`Manager`, `Media`, `Comunicação`, `System`, `Util`) e painel de detalhes por app (pacote, versão instalada, status offline/rede e atalho para abrir ou acessar ajustes do sistema).
- **Detecção automática de versões:** usa `<queries>` explícito no `AndroidManifest.xml` (sem `QUERY_ALL_PACKAGES`) e atualiza automaticamente via `ON_RESUME` ao voltar para o app.
- **Verificador de updates via GitHub Releases:** pré-configurado para `pongitV/KrillionApps` (alterável nas Configurações).
- **Tema e aparência:** AMOLED preto puro (`#000000`) e claro branco puro (`#FFFFFF`) com transição líquida Lua/Sol de 2 segundos, suporte a Material You e tela dedicada de Configurações.

## Permissões

- `android.permission.INTERNET`: usada exclusivamente quando o usuário solicita a verificação de releases no GitHub.

## Build e instalação

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:manager:assembleDebug
adb install -r "apps\manager\build\outputs\apk\debug\manager-debug.apk"
```
