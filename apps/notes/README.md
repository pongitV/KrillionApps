<div align="center">

<img src="../../assets/icons/notes.svg" alt="Krillion Notes" width="88" />

# Krillion Notes

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Editor de notas offline estilo Obsidian com livros e capítulos em pastas reais Markdown, aba **Graph** interativa, desenho vetorial e bloqueio por PIN.

</div>

- **Pacote:** `com.krillion.notes`
- **Versão:** `0.1.1.M`
- **Permissões:** Nenhuma (usa Photo Picker e SAF do sistema)
- **Backup / Exportação:** Backup JSON via SAF, exportação `.md` e **PDF (A4)**

## Recursos
- **Books e Capítulos Reais (Markdown):** aba **Books** (com ícone de livro) organizando livros e capítulos apoiados fisicamente em pastas e subpastas reais com arquivos `.md`.
- **Aba Graph Interativa:** grafo de conhecimento com zoom in/out, **nós sem sobreposição** e arrastáveis mantendo as conexões, além de popup de resumo com botão para abrir a nota.
- **Editor Completo, FAB com Sombra e Lixeira:** Markdown com preview, TOC, checklists, desenho vetorial, anexos, grade editável, menu `+` com sombra de destaque, confirmação de exclusão em **todos** os itens da Lixeira e bloqueio por PIN.
- **Interoperabilidade:** recebe textos e notas de contato vindos de Calculator, Clock, Tasks, SysInfo, Calendar e **Phone** (`contacts`).

## Referência Ideal e Comparativo
- **Referência:** Obsidian + Saber + Standard Notes
- **Já atendido:** livros/capítulos Markdown reais, aba Graph interativa sem colisão, busca regex, canvas vetorial, checklists, templates, confirmação em toda a Lixeira, PIN e exportação PDF/MD/JSON.
- **Próximos marcos ideais:** notas de voz e sincronização local criptografada (WebDAV/Syncthing).

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:notes:testDebugUnitTest :apps:notes:assembleDebug
adb install -r "apks\debug\krillion-notes-debug.apk"
```
