<div align="center">

<img src="../../assets/icons/clock.svg" alt="Krillion Clock" width="88" />

# Krillion Clock

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Relógio analógico e digital, fusos mundiais, alarmes, múltiplos timers e cronômetro **100% offline**.

</div>

- **Pacote:** `com.krillion.clock`
- **Versão:** `0.1.0`
- **Permissões:** Zero permissões
- **Backup / Exportação:** Backup JSON de alarmes/fusos via SAF e parciais em Markdown

## Recursos
- **Relógio Mundial:** mostrador analógico customizado, relógio digital e fusos horários salvos offline.
- **Alarmes:** contagem regressiva até o próximo disparo e repetição configurável por dia da semana.
- **Timers e Cronômetro:** múltiplos timers simultâneos (`+1m`, atalhos rápidos) e cronômetro com volta mais rápida/lenta.
- **Interoperabilidade:** envia parciais de voltas em Markdown direto para o **Notes**.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:clock:testDebugUnitTest :apps:clock:assembleDebug
adb install -r "apps\clock\build\outputs\apk\debug\clock-debug.apk"
```
