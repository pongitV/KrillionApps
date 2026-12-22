<div align="center">

<img src="../../assets/icons/messages.svg" alt="Krillion Messages" width="88" />

# Krillion Messages

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Gerenciador de SMS privado e offline com extrator de OTP, regras anti-spam por regex e respostas rápidas.

</div>

- **Pacote:** `com.krillion.messages`
- **Versão:** `0.1.0`
- **Permissões:** `READ_SMS` opcional sob demanda (zero acesso à rede)
- **Backup / Exportação:** Regras e modelos em JSON via SAF e compartilhamento da conversa em texto para **Notes**

## Recursos
- **Extrator automático de OTP (EN / PT-BR):** detecta códigos 2FA numéricos de 4 a 8 dígitos e exibe botão rápido de cópia direto no card da conversa.
- **Anti-spam configurável offline:** bloqueio por palavra-chave ou expressão regular (regex), com testador em tempo real para validar novas regras.
- **Filtros editáveis em dropdown:** crie, renomeie, edite regras (`state:unread`, `otp:true`, `tag:pinned`, `has_link:true`, `state:spam`, `state:archived` ou termo livre), reordene e remova filtros com busca por FAB flutuante.
- **Agendamento local e modelos:** lembretes de SMS agendados, modelos de resposta rápida e conversas fixadas/arquivadas.

## Referência Ideal e Comparativo
- **Referência:** QUIK (QKSMS) + Fossify Messages
- **Já atendido:** caixa SMS offline, extrator automático de OTP, regras anti-spam por regex, mensagens agendadas, modelos rápidos, fixar/arquivar e filtros editáveis.
- **Próximos marcos ideais:** suporte completo a anexos MMS e mensagens em grupo, handler padrão de SMS para envio/exclusão, ponte criptografada para RCS/SMS e exclusão automática de OTPs antigos após 24h.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:messages:testDebugUnitTest :apps:messages:assembleDebug
adb install -r "apks\debug\krillion-messages-debug.apk"
```
