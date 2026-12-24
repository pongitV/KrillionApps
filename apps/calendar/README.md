<div align="center">

<img src="../../assets/icons/calendar.svg" alt="Krillion Calendar" width="88" />

# Krillion Calendar

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Calendário mensal, semanal, grade de 3 dias e agenda com feriados mundiais, integração opcional ao Google Calendar e padrão `.ics`.

</div>

- **Pacote:** `com.krillion.calendar`
- **Versão:** `0.2.1`
- **Permissões:** `READ_CALENDAR` opcional sob demanda (para ler eventos e aniversários do Google Calendar / dispositivo)
- **Backup / Exportação:** Backup JSON e arquivos `.ics` (RFC 5545) via SAF

## Recursos
- **Mês, Semana, 3 Dias e Agenda:** grade mensal de 42 células, semana com números ISO opcionais, grade de 3 dias e agenda limpa com contagem regressiva (indicador de horários livres removido e aviso de dia vazio sem corte).
- **Feriados Mundiais:** catálogo integrado de feriados do mundo com filtro padrão no **Brasil** e filtro opcional por estado.
- **Google Calendar e Eventos:** leitura opcional dos eventos e aniversários sincronizados no aparelho, fuso horário independente por evento, recorrência e busca global entre ocorrências.
- **Interoperabilidade:** importação/exportação `.ics` via SAF e envio de eventos em Markdown para **Notes** ou **Tasks**.

## Referência Ideal e Comparativo
- **Referência:** Etar + Fossify Calendar + Proton Calendar
- **Já atendido:** feriados mundiais (BR e estados), leitura de eventos/aniversários do Google Calendar, visões mês/semana ISO/3 dias/agenda, fuso por evento, busca global, recorrência e `.ics` (RFC 5545).
- **Próximos marcos ideais:** sincronização CalDAV/DAVx5 bidirecional e edição direta em agendas externas.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:calendar:testDebugUnitTest :apps:calendar:assembleDebug
adb install -r "apks\debug\krillion-calendar-debug.apk"
```
