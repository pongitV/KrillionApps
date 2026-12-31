# Validação e distribuição da suíte

## Desenvolvimento

Execute na raiz com o SDK Android e o JDK configurados.

```powershell
.\gradlew.bat testAllDebug assembleSuiteUiTests
python tools/verify-suite.py --apks
.\tools\check-hygiene.ps1
```

O Gradle compila os APKs de depuração e de instrumentação dos módulos ativos. O verificador compara o catálogo com a lista de distribuição, confere identificadores e recursos de tradução e procura o teste de abertura no DEX de cada APK de instrumentação.

## Testes em Android

Use um emulador de teste com dados descartáveis e ABI compatível com os módulos nativos. Substitua o número de série pelo exibido por `adb devices`.

```powershell
.\tools\test-suite-ui.ps1 -Serial emulator-5554
```

Para registrar cinco amostras por app, acrescente `-Runs 5 | Export-Csv tempos.csv -NoTypeInformation -NoClobber` ao comando.

O script instala cada par de APKs e verifica se a janela aparece na abertura e após recriar a atividade. O tempo de abertura inclui a instrumentação. Para avaliar desempenho, compare a mesma ação com as mesmas mídias, no mesmo aparelho e com a mesma variante de build. Meça separadamente a inicialização, os quadros lentos e o pico de memória.

### Conferência manual

- Teste o histórico das abas, a rotação, o modo paisagem e o retorno após alternar de app. Verifique se a busca nas configurações leva à opção selecionada.
- Com TalkBack, teclado físico, fonte grande e animações desativadas, confira os controles do player, os interruptores, o teclado virtual e as confirmações destrutivas.
- Abra fotos e vídeos no Gallery, arraste a posição, pause, edite e volte à galeria. Confira a área útil em paisagem.
- No Notes, bloqueie uma nota e inspecione links, widgets e prévias. Cancele a exclusão e teste desfazer em um item de teste.
- Teste falta de conexão, permissão negada, arquivo inválido e cancelamento de downloads. Confira os dados antes e depois de fechar e reabrir cada app.

## Distribuição

1. Confira as cópias dos APKs publicados, seus hashes e o histórico de versões antes de preparar o próximo pacote. Mantenha as cópias em `release-backups/`. O comando `cleanApks` limpa apenas os diretórios de saída `apks/debug/` e `apks/release/`.
2. Aumente o `versionCode` de cada app alterado e mantenha o `versionName` igual à tag sem o prefixo `v`. Use o padrão `v0.3.5` para a suíte ou `v0.3.5-GALLERY-2` para uma correção individual. Esses exemplos já foram publicados.
3. Para a assinatura local configure `KRILLION_KEYSTORE_PATH`, `KRILLION_KEYSTORE_PASSWORD`, `KRILLION_KEY_ALIAS` e `KRILLION_KEY_PASSWORD`. Sem essa configuração completa o Gradle usa a chave de depuração local. Confirme a continuidade do certificado antes de distribuir.
4. Compile com `assembleAllRelease` ou `:apps:gallery:assembleRelease`. O script do Windows aceita os arquivos locais com prefixo `krillion-` e usa nomes como `gallery-release.apk` no GitHub.
5. Valide sem acessar o GitHub. A verificação usa o certificado da série 0.3.5 por padrão e aceita o SHA-256 esperado em `KRILLION_SIGNER_SHA256`. O exemplo abaixo pressupõe um APK da versão indicada.

```powershell
.\tools\publish-release.ps1 -Tag v0.3.5-GALLERY-2 -Files apks\release\krillion-gallery-release.apk -ValidateOnly
```

A publicação local, quando autorizada, usa o mesmo comando sem `-ValidateOnly`. O script preserva arquivos existentes, verifica o SHA-256 do envio e atualiza o índice local. Confira o índice antes de incorporá-lo ao repositório.

O fluxo manual do GitHub Actions exige uma tag, o segredo `KRILLION_KEYSTORE_BASE64`, os três segredos de senha e alias acima e a variável `KRILLION_SIGNER_SHA256`. Mantenha a chave e as senhas fora do repositório.
