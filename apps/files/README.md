<div align="center">

<img src="../../assets/icons/files.svg" alt="Krillion Files" width="88" />

# Krillion Files

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Explorador de arquivos local, via SAF e transferência na rede local (LocalSend v2) com criptografia, renomeação em lote e análise de duplicados.

</div>

- **Pacote:** `com.krillion.files`
- **Versão:** `0.1.0`
- **Permissões:** `INTERNET`, `ACCESS_WIFI_STATE`, `CHANGE_WIFI_MULTICAST_STATE` usados sob demanda apenas na aba de envio na rede local (LAN); acesso ao armazenamento via SAF
- **Backup / Exportação:** Envio seguro por `FileProvider`, LocalSend LAN + compartilhamento web por navegador/QR e pacotes `.zip`

## Recursos
- **Exploração e Filtros Editáveis:** pastas locais e diretórios SAF vinculados com filtros em dropdown (criar, editar, reordenar e apagar), busca por FAB flutuante, favoritos e ordenação.
- **LocalSend v2 e Rede Local:** descoberta multicast na LAN, recebimento/envio compatível com LocalSend v2, servidor HTTP para navegador e código QR de acesso rápido.
- **Ferramentas em Lote e Criptografia:** renomeação em lote com expressões regulares (regex) e pré-visualização, além de cifragem/decifragem local AES-256-GCM (`.kenc`).
- **Armazenamento e Duplicados:** gráfico de uso das pastas locais, detector de arquivos duplicados por hash SHA-256 e inspetor/extrator `.zip` com proteção Zip-Slip.

## Referência Ideal e Comparativo
- **Referência:** MiXplorer + Material Files + LocalSend
- **Já atendido:** explorador local e SAF, descoberta/envio LocalSend v2 na LAN com servidor HTTP/QR, criptografia AES-256-GCM (`.kenc`), renomeação em lote por regex, detector SHA-256 de duplicados, inspetor/extrator `.zip` e filtros editáveis.
- **Próximos marcos ideais:** montagens de rede SMB/SFTP/FTP/WebDAV, suporte a arquivos `7z`/`tar`/`rar`, navegador root do sistema e visualizador integrado de código/hex com treemap de disco.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:files:testDebugUnitTest :apps:files:assembleDebug
adb install -r "apks\debug\krillion-files-debug.apk"
```
