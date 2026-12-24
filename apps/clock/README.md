<div align="center">

<img src="../../assets/icons/clock.svg" alt="Krillion Clock" width="88" />

# Krillion Clock

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Relógio analógico e digital com ícone animado em tempo real, ciclo de sono com guia científico, fusos horários, alarmes, timers customizáveis e cronômetro offline.

</div>

- **Pacote:** `com.krillion.clock`
- **Versão:** `0.1.1.R`
- **Permissões:** `SCHEDULE_EXACT_ALARM`, `POST_NOTIFICATIONS`, `VIBRATE` e `RECEIVE_BOOT_COMPLETED` (zero acesso à rede)
- **Backup / Exportação:** Backup JSON de alarmes/fusos via SAF e exportação de voltas em CSV/Markdown

## Recursos
- **Ciclo de Sono no Topo da Aba Alarmes:** ícone animado de **Sol ou Lua** conforme o horário de acordar escolhido, campo direto para customizar o horário, botão com todos os ciclos (90 min), guia científico de horas ideais por idade e dicas para dormir melhor.
- **Relógio Mundial Simplificado:** comparação de reuniões entre fusos usando apenas campo direto de horário (slider removido).
- **Timers Customizáveis e Cronômetro:** foco em timers criados diretamente pelo usuário com presets rápidos (sem modos Interval/Pomodoro/HIIT nem botão redundante de custom) e cronômetro com voltas e exportação CSV.
- **Interoperabilidade:** envia parciais de voltas em Markdown direto para o **Notes**.

## Referência Ideal e Comparativo
- **Referência:** Fossify Clock + Sleep as Android
- **Já atendido:** ícone animado ao vivo, ciclo de sono com animação Sol/Lua e guia científico por idade, fusos com horário direto, alarmes recorrentes, timers customizáveis e cronômetro CSV.
- **Próximos marcos ideais:** volume crescente suave (fade-in) com desafios de matemática/QR para dispensar alarmes e detecção de sono por sensor.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:clock:testDebugUnitTest :apps:clock:assembleDebug
adb install -r "apks\debug\krillion-clock-debug.apk"
```
