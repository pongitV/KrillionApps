<div align="center">

<img src="../../assets/icons/notes.svg" alt="Krillion Notes" width="88" />

# Krillion Notes

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Editor de notas offline com suporte a Markdown, checklists, desenho vetorial, pastas e bloqueio por PIN.

</div>

- **Pacote:** `com.krillion.notes`
- **Versão:** `0.1.0`
- **Permissões:** Nenhuma (usa Photo Picker e SAF do sistema)
- **Backup / Exportação:** Backup JSON via SAF, exportação `.md` e **PDF (A4)**

## Recursos
- **Editor completo e Modelos:** Markdown com preview, desfazer/refazer, checklists, anexos de foto, desenho vetorial, estatísticas de palavras/leitura, índice automático (TOC) e modelos personalizados.
- **Organização, Wiki Links e Filtros Editáveis:** pastas editáveis, dropdown de filtros por tags, busca por FAB flutuante, links internos `[[Wiki Links]]` com backlinks e Lixeira.
- **Privacidade:** bloqueio por PIN (SHA-256 com salt) e zero telemetria.
- **Interoperabilidade:** recebe textos e listas via `ACTION_SEND` vindos de Calculator, Clock, Tasks, SysInfo e Calendar.

## Referência Ideal e Comparativo
- **Referência:** Obsidian + Saber + Standard Notes
- **Já atendido:** Markdown com preview e TOC, wikilinks e backlinks, canvas vetorial, checklists, anexos de foto, templates, bloqueio por PIN, lixeira e exportação PDF/MD/JSON.
- **Próximos marcos ideais:** visão em grafo dos wikilinks, busca full-text por regex com destaque, notas de voz e sincronização local criptografada (WebDAV/Syncthing).

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:notes:testDebugUnitTest :apps:notes:assembleDebug
adb install -r "apks\debug\krillion-notes-debug.apk"
```
