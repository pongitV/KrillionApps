<div align="center">

<img src="../../assets/icons/sysinfo.svg" alt="Krillion System Info" width="88" />

# Krillion System Info

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Monitor local de hardware, memória, bateria e sensores **100% offline** e sem permissões de rede.

</div>

- **Pacote:** `com.krillion.sysinfo`
- **Versão:** `0.1.0`
- **Permissões:** Zero permissões perigosas ou de rede
- **Backup / Exportação:** Relatório técnico em Markdown (`.md`) via SAF ou compartilhamento

## Recursos
- **Resumo:** modelo, Android, patch de segurança, kernel, uptime, barras de RAM/armazenamento e bateria em tempo real.
- **Hardware:** núcleos da CPU, ABIs, faixas de frequência, resolução da tela, taxa de atualização e HDR.
- **Sensores:** lista pesquisável com leitura de hardware ao vivo.
- **Interoperabilidade:** exporta ou compartilha o diagnóstico completo em Markdown direto para o **Notes**.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:sysinfo:testDebugUnitTest :apps:sysinfo:assembleDebug
adb install -r "apps\sysinfo\build\outputs\apk\debug\sysinfo-debug.apk"
```
