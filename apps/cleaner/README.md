<div align="center">

<img src="../../assets/icons/cleaner.svg" alt="Krillion Cleaner" width="88" />

# Krillion Cleaner

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Limpador de armazenamento offline inspirado no SD Maid SE / Pro para remover resíduos, pastas vazias, duplicatas e analisar espaço localmente.

</div>

- **Pacote:** `com.krillion.cleaner`
- **Versão:** `0.2.1`
- **Permissões:** `MANAGE_EXTERNAL_STORAGE` e `QUERY_ALL_PACKAGES` (zero acesso à rede, zero telemetria)
- **Backup / Exportação:** Exclusão permanente apenas após confirmação explícita do usuário

## Recursos
- **CorpseFinder, SystemCleaner e AppCleaner:** identifica pastas residuais de apps desinstalados, pastas vazias, arquivos temporários (`.tmp`, `.log`, `.bak`), miniaturas, APKs antigos e caches acessíveis.
- **Deduplicator SHA-256:** detecta fotos, vídeos, áudios e documentos idênticos com atalhos rápidos para manter o mais novo ou o mais antigo.
- **StorageAnalyzer e Swiper Rápido:** divisão de uso por categoria, lista dos maiores arquivos e revisão rápida de arquivos grandes (Manter / Excluir).
- **Controles Diretos e Filtros Editáveis:** limites numéricos digitáveis para tamanho e idade mínimos (`KrillionDirectNumberInput`), grade customizável e filtros editáveis em dropdown (`type:corpse`, `type:temp`, `type:empty`, `type:apk`, `type:cache`).

## Referência Ideal e Comparativo
- **Referência:** SD Maid SE / Pro
- **Já atendido:** CorpseFinder, SystemCleaner, AppCleaner (caches acessíveis), Deduplicator SHA-256, StorageAnalyzer, Swiper Rápido, limites numéricos customizáveis e filtros editáveis.
- **Próximos marcos ideais:** suporte a Accessibility/Shizuku para limpeza automática de caches privados de terceiros e agendamento periódico local.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:cleaner:testDebugUnitTest :apps:cleaner:assembleDebug
adb install -r "apks\debug\krillion-cleaner-debug.apk"
```
