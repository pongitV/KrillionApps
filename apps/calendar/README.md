<div align="center">

<img src="../../assets/icons/calendar.svg" alt="Krillion Calendar" width="88" />

# Krillion Calendar

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Calendário mensal e agenda futura **100% offline** com importação e exportação padrão iCalendar (`.ics`).

</div>

- **Pacote:** `com.krillion.calendar`
- **Versão:** `0.1.0`
- **Permissões:** Zero permissões
- **Backup / Exportação:** Backup JSON e arquivos `.ics` (RFC 5545) via SAF

## Recursos
- **Mês e Agenda:** grade mensal de 42 células com marcadores de eventos e agenda pesquisável para os próximos 45 dias.
- **Recorrência:** eventos únicos, diários, semanais, mensais e anuais.
- **Interoperabilidade:** importação/exportação `.ics` via SAF e envio de eventos em Markdown para **Notes** ou **Tasks**.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:calendar:testDebugUnitTest :apps:calendar:assembleDebug
adb install -r "apps\calendar\build\outputs\apk\debug\calendar-debug.apk"
```
