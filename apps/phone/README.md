<div align="center">

<img src="../../assets/icons/phone.svg" alt="Krillion Phone" width="88" />

# Krillion Phone

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Discador offline com busca T9, suporte a Dual SIM, discagem rápida (`1-9`) e bloqueador de chamadas por curinga/regex.

</div>

- **Pacote:** `com.krillion.phone`
- **Versão:** `0.1.0`
- **Permissões:** `CALL_PHONE`, `READ_CALL_LOG`, `READ_CONTACTS`, `READ_PHONE_STATE` opcionais sob demanda (zero acesso à rede)
- **Backup / Exportação:** Backup JSON de regras de bloqueio e discagem rápida via SAF

## Recursos
- **Teclado T9 e Dual SIM:** filtragem instantânea de contatos por dígitos T9 ou número, tons DTMF, seletor de chip e discagem rápida ao manter pressionado (`1-9`).
- **Histórico com Filtros Editáveis:** dropdown de filtros (`perdidas`, `recebidas`, `efetuadas`, `bloqueadas`, `dur_min:>5`) ou criação de regras customizadas.
- **Bloqueador de Chamadas:** bloqueio local de desconhecidos e regras Exatas, Curinga (`+27*`) ou Regex com testador de números em tempo real.

## Referência Ideal e Comparativo
- **Referência:** Fossify Phone + Yet Another Call Blocker
- **Já atendido:** discador T9 offline, seleção de Dual SIM, discagem rápida, filtros editáveis de histórico e bloqueio de chamadas por regex.
- **Próximos marcos ideais:** interface de chamada própria via `InCallService`, gravação local (onde o SO permitir), importação offline de base comunitária de spam e suporte a contas VoIP/SIP.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:phone:testDebugUnitTest :apps:phone:assembleDebug
adb install -r "apks\debug\krillion-phone-debug.apk"
```
