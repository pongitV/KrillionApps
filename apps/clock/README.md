<div align="center">

<img src="../../assets/icons/clock.svg" alt="Krillion Clock" width="88" />

# Krillion Clock

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Relógio analógico e digital com ícone animado em tempo real, fusos mundiais, alarmes, múltiplos timers e cronômetro offline.

</div>

- **Pacote:** `com.krillion.clock`
- **Versão:** `0.1.0`
- **Permissões:** Nenhuma
- **Backup / Exportação:** Backup JSON de alarmes/fusos via SAF e parciais em Markdown

## Recursos
- **Relógio Mundial e Sono:** mostrador analógico, relógio digital, ícone animado ao vivo na tela inicial, slider de comparação entre fusos e calculadora de ciclos de sono (90 min).
- **Grupos Editáveis e Alarmes com Desafio:** grupos de alarmes customizáveis com ativação em lote, repetição semanal e desafio opcional de aritmética para desligar.
- **Timers, Intervalos HIIT/Pomodoro e Cronômetro:** múltiplos timers, presets editáveis de foco/treino com executor ao vivo e cronômetro com destaques de volta.
- **Interoperabilidade:** envia parciais de voltas em Markdown direto para o **Notes**.

## Referência Ideal e Comparativo
- **Referência:** Fossify Clock + Sleep as Android
- **Já atendido:** ícone animado em tempo real, relógio analógico/digital, fusos horários com slider de reunião, grupos de alarmes recorrentes, múltiplos timers/intervalos e cronômetro com parciais.
- **Próximos marcos ideais:** volume crescente suave (fade-in) com desafios de matemática/QR para dispensar alarmes, acompanhamento de ciclos de sono e exportação de voltas do cronômetro em CSV.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:clock:testDebugUnitTest :apps:clock:assembleDebug
adb install -r "apks\debug\krillion-clock-debug.apk"
```
