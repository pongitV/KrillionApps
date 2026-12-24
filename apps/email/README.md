<div align="center">

<img src="../../assets/icons/email.svg" alt="Krillion Email" width="88" />

# Krillion Email

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Cliente IMAP/SMTP direto inspirado no K-9 Mail / Thunderbird com abas inferiores, caixa unificada multi-conta e escudo de privacidade.

</div>

- **Pacote:** `com.krillion.email`
- **Versão:** `0.1.1.U`
- **Permissões:** `INTERNET` (usada apenas sob demanda para conexões IMAP/SMTP diretas; zero telemetria)
- **Backup / Exportação:** Backup JSON seguro via SAF (senhas automaticamente removidas) e compartilhamento em texto/Markdown

## Recursos
- **Navegação por Abas Inferiores:** acesso ergonômico em `NavigationBar` no rodapé da tela.
- **Cliente IMAP/SMTP direto multi-provedor:** sincroniza caixas via TLS (porta 993) e envia via SMTPS (465) ou STARTTLS (587), com presets inspirados no K-9 Mail para Fastmail, Posteo, Disroot, Gmail (App Password) e servidores customizados.
- **Escudo de Privacidade local:** bloqueia imagens remotas / pixels 1x1 antes da renderização, exibe badges de anexos MIME e remove parâmetros `utm_*`, `fbclid`, `gclid`, `mc_cid` e `mc_eid` de URLs.
- **Caixa Unificada e Filtros Editáveis:** seletor de pasta (`Inbox`/`Sent`/`Drafts`/`Archive`/`Trash`), filtros customizáveis (`state:unread`, `tag:starred`, `has_attach:true`, `trackers:true`, `from:`, `account:`), busca flutuante e grade editável.

## Referência Ideal e Comparativo
- **Referência:** FairEmail + Thunderbird for Android (K-9 Mail)
- **Já atendido:** abas inferiores, cliente IMAP/SMTP direto multi-provedor, caixa unificada, badges MIME, escudo contra pixels rastreadores, limpeza de URLs e filtros editáveis.
- **Próximos marcos ideais:** push via IMAP IDLE e OAuth2/XOAUTH2, criptografia ponta a ponta OpenPGP/Autocrypt e compositor HTML rico.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:email:testDebugUnitTest :apps:email:assembleDebug
adb install -r "apks\debug\krillion-email-debug.apk"
```
