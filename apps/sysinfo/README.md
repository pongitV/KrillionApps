<div align="center">

<img src="../../assets/icons/sysinfo.svg" alt="Krillion System Info" width="88" />

# Krillion System Info

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Inspetor offline de sistema, saúde da bateria, GPU, câmeras, codecs, memória e sensores ao vivo.

</div>

- **Pacote:** `com.krillion.sysinfo`
- **Versão:** `0.1.0`
- **Permissões:** Nenhuma permissão de rede ou sensível
- **Backup / Exportação:** Relatório técnico completo em Markdown (`.md`) via SAF ou compartilhamento

## Recursos
- **Resumo, Rede Local e Gráficos:** dispositivo, SoC, arquitetura, Build ID, bootloader, baseband, WebView, deep sleep, criptografia, SELinux, ADB/root, RAM/swap/heap, partições, interfaces locais e histórico ao vivo em gráfico sparkline.
- **Bateria:** saúde reportada e capacidade estimada (%), histórico térmico em sparkline, ciclos de carga, mAh nominal/cheio/restante, corrente, potência (W), temperatura, tensão e zonas térmicas do kernel.
- **Hardware e Diagnóstico de Tela:** CPU por núcleo, sparkline de clock, GPU (OpenGL ES/Vulkan), câmeras, codecs HW/SW e teste de tela cheia para pixels/cores e multi-touch.
- **Sensores com Filtros Editáveis:** dropdown de filtros customizáveis (`Motion`, `Wake-up`, `vendor:` ou palavras-chave), busca flutuante e leitura ao vivo do hardware.
- **Interoperabilidade:** exporta ou compartilha todo o diagnóstico em Markdown direto para o **Notes**.

## Referência Ideal e Comparativo
- **Referência:** DevCheck + AIDA64 + Castro
- **Já atendido:** SO/segurança/SELinux, saúde e ciclos da bateria, CPU/GPU/ABI, tela/HDR, câmeras, codecs de mídia, gráficos ao vivo de sensores com filtros editáveis e exportação em Markdown.
- **Próximos marcos ideais:** overlay flutuante de temperatura e clock CPU/GPU ao vivo, benchmark de armazenamento/RAM, analisador de sinal Wi-Fi/celular e monitor de wakelocks/consumo.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:sysinfo:testDebugUnitTest :apps:sysinfo:assembleDebug
adb install -r "apks\debug\krillion-sysinfo-debug.apk"
```
