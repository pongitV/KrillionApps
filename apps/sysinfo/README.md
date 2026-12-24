<div align="center">

<img src="../../assets/icons/sysinfo.svg" alt="Krillion System Info" width="88" />

# Krillion System Info

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Inspetor offline de sistema com **amostragem contínua em tempo real**, gráficos animados, saúde da bateria, CPU/GPU, Wi-Fi Analyzer, benchmark e sensores ao vivo.

</div>

- **Pacote:** `com.krillion.sysinfo`
- **Versão:** `0.1.1`
- **Permissões:** Nenhuma permissão de rede ou sensível
- **Backup / Exportação:** Relatório técnico completo em Markdown (`.md`) via SAF ou compartilhamento

## Recursos
- **Monitoramento Contínuo em Tempo Real:** enquanto o app está aberto, métricas e gráficos **sparkline animados** atualizam continuamente (mesmo com pequenas variações), sem depender de toques manuais.
- **Resumo, Rede Local e Benchmark:** dispositivo, SoC, arquitetura, Build ID, bootloader, baseband, WebView, deep sleep, criptografia, SELinux, ADB/root, RAM/swap/heap, partições, analisador Wi-Fi e benchmark local CPU/I/O.
- **Bateria e Térmica:** saúde e capacidade estimada (%), histórico térmico em sparkline, ciclos de carga, mAh, corrente, potência (W), tensão e zonas térmicas do kernel.
- **Hardware, Tela e Sensores:** CPU por núcleo, GPU (OpenGL ES/Vulkan), câmeras, codecs HW/SW, teste de tela/multi-touch, grade editável, filtros em dropdown e envio do diagnóstico em Markdown para o **Notes**.

## Referência Ideal e Comparativo
- **Referência:** DevCheck + AIDA64 + Castro
- **Já atendido:** amostragem contínua ao vivo com sparklines animados, SO/SELinux, saúde/ciclos da bateria, CPU/GPU, Wi-Fi Analyzer, benchmark CPU/I/O, tela/multi-touch, sensores e relatório MD.
- **Próximos marcos ideais:** overlay flutuante de temperatura e clock CPU/GPU, analisador celular e monitor de wakelocks.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:sysinfo:testDebugUnitTest :apps:sysinfo:assembleDebug
adb install -r "apks\debug\krillion-sysinfo-debug.apk"
```
