<div align="center">

<img src="../../assets/icons/sysinfo.svg" alt="Krillion System Info" width="88" />

# Krillion System Info

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Monitor completo de sistema, saúde da bateria, GPU, câmeras, codecs, memória e sensores **100% offline** e sem permissões extras.

</div>

- **Pacote:** `com.krillion.sysinfo`
- **Versão:** `0.1.0`
- **Permissões:** Zero permissões perigosas ou de rede
- **Backup / Exportação:** Relatório técnico completo em Markdown (`.md`) via SAF ou compartilhamento

## Recursos
- **Resumo:** dispositivo, SoC, arquitetura, Build ID, bootloader, baseband, WebView, deep sleep, criptografia, ADB/root, RAM/swap/buffers/heap e partições `/data` e `/system`.
- **Bateria:** saúde reportada e capacidade estimada (%), ciclos de carga, mAh nominal/cheio/restante, corrente atual/média, potência (W), temperatura, tensão, estimativa de carga, modo economia e zonas térmicas do kernel.
- **Hardware:** núcleos da CPU ao vivo com *governor*, GPU (OpenGL ES, renderer EGL e Vulkan), tela (polegadas físicas, bucket DPI, taxas suportadas, HDR, ampla gama e brilho), câmeras, codecs HW/SW e recursos do aparelho.
- **Sensores:** lista pesquisável com indicador de wake-up e leitura ao vivo dos eixos do hardware.
- **Interoperabilidade:** exporta ou compartilha todo o diagnóstico em Markdown direto para o **Notes**.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:sysinfo:testDebugUnitTest :apps:sysinfo:assembleDebug
adb install -r "apps\sysinfo\build\outputs\apk\debug\sysinfo-debug.apk"
```
