<div align="center">

<img src="../../assets/icons/files.svg" alt="Krillion Files" width="88" />

# Krillion Files

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Explorador de arquivos que abre direto na raiz do armazenamento, com seletor nativo para mídia, LocalSend v2 (LAN + HTTP/QR), criptografia `.kenc` e ferramentas em lote.

</div>

- **Pacote:** `com.krillion.files`
- **Versão:** `0.1.1.V`
- **Permissões:** `INTERNET`, `ACCESS_WIFI_STATE` e `CHANGE_WIFI_MULTICAST_STATE` usados sob demanda apenas na aba de envio na rede local (LAN); acesso ao armazenamento via SAF e `FileProvider`
- **Backup / Exportação:** Envio seguro por `FileProvider`, LocalSend LAN + compartilhamento web por navegador/QR e pacotes `.zip`

## Recursos
- **Navegação Direta na Raiz:** abre diretamente na pasta raiz do armazenamento do celular (sem ícone redundante de criar pasta no topo), com filtros em dropdown, grade editável, favoritos e busca por FAB flutuante.
- **Abertura Nativa de Imagens e Vídeos:** usa `FileProvider` com `Intent.createChooser` e `clipData` para oferecer o seletor de galeria/player ao tocar em fotos ou vídeos.
- **LocalSend v2 e Rede Local:** descoberta multicast na LAN, recebimento/envio compatível com LocalSend v2, servidor HTTP para navegador e código QR.
- **Ferramentas Avançadas:** treemap de espaço, visualizador Texto/Hex, renomeação em lote por regex, cifragem/decifragem AES-256-GCM (`.kenc`), detector de duplicados SHA-256 e inspetor/extrator `.zip` com proteção Zip-Slip.

## Referência Ideal e Comparativo
- **Referência:** MiXplorer + Material Files + LocalSend
- **Já atendido:** abertura na raiz do armazenamento, chooser nativo para fotos/vídeos (`FileProvider`), LocalSend v2 LAN + HTTP/QR, treemap visual, viewer Texto/Hex, `.kenc`, regex em lote, SHA-256 e `.zip`.
- **Próximos marcos ideais:** montagens de rede SMB/SFTP/FTP/WebDAV, suporte a arquivos `7z`/`tar`/`rar` e navegador root do sistema.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:files:testDebugUnitTest :apps:files:assembleDebug
adb install -r "apks\debug\krillion-files-debug.apk"
```
