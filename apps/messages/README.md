<div align="center">

<img src="../../assets/icons/messages.svg" alt="Krillion Messages" width="88" />

# Krillion Messages

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Gerenciador de SMS privado e offline com abas inferiores, telas cheias de conversa e envio com contatos, extrator OTP e anti-spam por regex.

</div>

- **Pacote:** `com.krillion.messages`
- **Versão:** `0.1.1.O`
- **Permissões:** `READ_SMS`, `SEND_SMS`, `RECEIVE_SMS` e `READ_CONTACTS` (zero acesso à rede)
- **Backup / Exportação:** Regras e modelos em JSON via SAF e compartilhamento da conversa em texto para **Notes**

## Recursos
- **Abas Inferiores e Telas Cheias:** navegação em `NavigationBar` no rodapé; ao tocar em uma conversa ou criar mensagem, abre uma tela dedicada com seletor de contatos (em vez de popups).
- **OTP com Destaque e Limpeza:** extrator automático de códigos 2FA (EN / PT-BR) com botão de cópia, **borda destacada na cor do tema** em mensagens OTP e limpeza em 1 toque de OTPs > 24h.
- **Respostas Rápidas e Organização:** quick replies agrupadas em botão de menu compacto, ícone de lixeira com confirmação ao lado do pin, fixar/arquivar e grade editável.
- **Anti-spam e Agendamento:** regras por palavra-chave ou regex com testador ao vivo e lembretes de envio agendado.

## Referência Ideal e Comparativo
- **Referência:** QUIK (QKSMS) + Fossify Messages
- **Já atendido:** abas inferiores, telas cheias conversa/envio com contatos, respostas rápidas em menu, OTP com borda temática e limpeza > 24h, anti-spam regex, lixeira com confirmação e agendamento.
- **Próximos marcos ideais:** suporte completo a anexos MMS/grupos, handler SMS padrão completo e ponte criptografada.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:messages:testDebugUnitTest :apps:messages:assembleDebug
adb install -r "apks\debug\krillion-messages-debug.apk"
```
