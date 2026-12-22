<div align="center">

<img src="../../assets/icons/calendar.svg" alt="Krillion Calendar" width="88" />

# Krillion Calendar

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Calendário mensal, semanal e agenda futura offline com importação e exportação padrão iCalendar (`.ics`).

</div>

- **Pacote:** `com.krillion.calendar`
- **Versão:** `0.1.0`
- **Permissões:** Nenhuma
- **Backup / Exportação:** Backup JSON e arquivos `.ics` (RFC 5545) via SAF

## Recursos
- **Mês, Semana e Agenda:** grade mensal de 42 células, visualização semanal dedicada com números de semana ISO opcionais e agenda com contagem regressiva de dias.
- **Categorias Editáveis, Dropdowns e Horários Livres:** editor compacto com dropdowns para recorrência, categoria e lembrete, além de localizador automático de intervalos livres no dia.
- **Recorrência:** eventos únicos, diários, semanais, mensais e anuais.
- **Interoperabilidade:** importação/exportação `.ics` via SAF e envio de eventos em Markdown para **Notes** ou **Tasks**.

## Referência Ideal e Comparativo
- **Referência:** Etar + Fossify Calendar + Proton Calendar
- **Já atendido:** visões mensal, semanal ISO e agenda, eventos recorrentes, categorias customizadas, lembretes, editores em dropdown e importação/exportação `.ics` (RFC 5545).
- **Próximos marcos ideais:** grade de linha do tempo de 3 dias e semana, sincronização local CalDAV/DAVx5, eventos com fuso horário independente e busca global entre ocorrências recorrentes.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:calendar:testDebugUnitTest :apps:calendar:assembleDebug
adb install -r "apks\debug\krillion-calendar-debug.apk"
```
