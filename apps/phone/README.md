<div align="center">

<img src="../../assets/icons/phone.svg" alt="Krillion Phone" width="88" />

# Krillion Phone

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Discador offline silencioso com busca T9, Dual SIM, aba **Contatos** integrada (fusão do Krillion Contacts) e bloqueador inteligente com sugestões de spam.

</div>

- **Pacote:** `com.krillion.phone`
- **Versão:** `0.1.1.T`
- **Permissões:** `CALL_PHONE`, `READ_CALL_LOG`, `READ_CONTACTS`, `WRITE_CONTACTS` e `READ_PHONE_STATE` (zero acesso à rede)
- **Backup / Exportação:** Backup JSON de regras de bloqueio/discagem rápida via SAF e notas de contato sincronizadas na pasta `contacts` do **Krillion Notes**

## Recursos
- **Contatos Integrados (estilo Samsung Phone):** substitui a antiga aba de discagem rápida por uma lista completa de contatos com fixados no topo, filtros, botão **`+`** abrindo tela nativa `AddContactScreen`, múltiplos telefones e **notas por contato sincronizadas com o Notes**.
- **Teclado T9 Silencioso e Dual SIM:** filtragem instantânea por dígitos T9 ou número, respeito ao modo silencioso do celular (sem som ao digitar no mudo) e seleção de chip Dual SIM.
- **Bloqueador Redesenhado e Sugestões de Spam:** visual organizado com regras Exatas, Curinga (`+27*`) ou Regex, detecção automática dos números mais recusados e **botão abrindo tela dedicada de sugestões de bloqueio**.
- **Histórico com Filtros Editáveis:** dropdown de filtros (`perdidas`, `recebidas`, `efetuadas`, `bloqueadas`, `dur_min:>5`), grade editável e opção de definir como app padrão nas Configurações.

## Referência Ideal e Comparativo
- **Referência:** Fossify Phone + Samsung Phone + Yet Another Call Blocker
- **Já atendido:** discador T9 silencioso, Dual SIM, aba Contatos integrada (fixados, `+` nativo, notas no Notes), bloqueador redesenhado com detecção/tela de sugestões de spam, filtros editáveis e regex.
- **Próximos marcos ideais:** interface de chamada própria via `InCallService`, gravação local (onde o SO permitir) e suporte a VoIP/SIP.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:phone:testDebugUnitTest :apps:phone:assembleDebug
adb install -r "apks\debug\krillion-phone-debug.apk"
```
