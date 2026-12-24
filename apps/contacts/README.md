<div align="center">

<img src="../../assets/icons/contacts.svg" alt="Krillion Contacts" width="88" />

# Krillion Contacts

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Agenda telefônica offline com favoritos, grupos, mesclagem de duplicados e importação/exportação vCard (`.vcf`).

</div>

> **Módulo fundido (a partir da `v0.1.1`):** os recursos de contatos foram integrados diretamente ao **[Krillion Phone](../phone/README.md)**. Este módulo permanece no repositório apenas como referência histórica.

- **Pacote:** `com.krillion.contacts`
- **Versão:** `0.1.0`
- **Permissões:** Opcional `READ_CONTACTS` sob demanda apenas ao importar contatos do sistema
- **Backup / Exportação:** Backup JSON e arquivos vCard `.vcf` (RFC 6350) via SAF

## Recursos
- **Contatos e Aniversários:** busca por FAB flutuante (nome, número, e-mail, empresa ou grupo) com cartão de próximos aniversários e atalhos para discador, SMS e e-mail.
- **Grupos Editáveis e Campos Extras:** criação, edição, reordenação e remoção de grupos em dropdown, além de campos customizados sincronizados em vCard (`X-KRILLION-*`).
- **vCard (`.vcf`), QR Code e Duplicados:** leitura/gravação `.vcf` via SAF, compartilhamento instantâneo por QR Code vCard, mesclagem de duplicados e importação opcional da agenda do Android.
- **Interoperabilidade:** recebe textos via `ACTION_SEND` e envia fichas de contato em Markdown para o **Notes**.

## Referência Ideal e Comparativo
- **Referência:** Fossify Contacts + Simple Contacts
- **Já atendido:** favoritos, grupos e filtros editáveis, campos extras, detecção e mesclagem de duplicados, compartilhamento por QR vCard e importação/exportação `.vcf`.
- **Próximos marcos ideais:** sincronização CardDAV, recorte de foto com Caller ID integrado ao **Krillion Phone**, lembretes de aniversário integrados ao **Krillion Calendar** e contatos privados criptografados.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:contacts:testDebugUnitTest :apps:contacts:assembleDebug
adb install -r "apks\debug\krillion-contacts-debug.apk"
```
