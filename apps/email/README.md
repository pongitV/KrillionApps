<div align="center">

<img src="../../assets/icons/email.svg" alt="Krillion Email" width="88" />

# Krillion Email

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Cliente IMAP/SMTP direto com escudo contra pixels rastreadores, limpeza de URLs e filtros editáveis em barra unificada.

</div>

- **Pacote:** `com.krillion.email`
- **Versão:** `0.1.0`
- **Permissões:** `INTERNET` (usada apenas sob demanda para conexões IMAP/SMTP diretas; zero telemetria)
- **Backup / Exportação:** Backup JSON seguro via SAF (senhas automaticamente removidas) e compartilhamento em texto/Markdown

## Recursos
- **Cliente IMAP/SMTP direto em Kotlin puro:** sincroniza caixas via sockets TLS (porta 993) e envia via SMTPS (465) ou STARTTLS (587), com presets em dropdown para Fastmail, Posteo, Disroot, Gmail (App Password) e servidores customizados.
- **Escudo de Privacidade local:** detecta e bloqueia imagens remotas / pixels 1x1 antes da renderização e remove parâmetros como `utm_*`, `fbclid`, `gclid`, `mc_cid` e `mc_eid` de URLs.
- **Barra Unificada Pasta + Filtros Editáveis:** linha única combinando seletor de pasta (`Inbox`/`Sent`/`Drafts`/`Archive`/`Trash`) e filtros customizados (`state:unread`, `tag:starred`, `has_attach:true`, `trackers:true`, `from:`, `account:`), mais busca por FAB flutuante.
- **Fluxo local completo:** rascunhos locais, arquivo, lixeira, marcação de lido/estrela e exportação segura com redação de senhas.

## Referência Ideal e Comparativo
- **Referência:** FairEmail + Thunderbird for Android (K-9 Mail)
- **Já atendido:** cliente IMAP/SMTP direto, presets de provedor, barra unificada pasta/filtro, escudo contra pixels rastreadores, limpeza de parâmetros em URLs e filtros editáveis.
- **Próximos marcos ideais:** push em segundo plano via IMAP IDLE e OAuth2/XOAUTH2, criptografia ponta a ponta OpenPGP/Autocrypt, compositor HTML rico com anexos/imagens inline e caixa de entrada unificada multi-conta.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:email:testDebugUnitTest :apps:email:assembleDebug
adb install -r "apks\debug\krillion-email-debug.apk"
```
