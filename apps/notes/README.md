<div align="center">

<img src="../../assets/icons/notes.svg" alt="Krillion Notes" width="88" />

# Krillion Notes

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Bloco de notas completo **100% offline** e sem telemetria com Markdown, checklists, desenho vetorial, pastas e PIN.

</div>

- **Pacote:** `com.krillion.notes`
- **Versão:** `0.1.0`
- **Permissões:** Zero permissões (Photo Picker e SAF nativos)
- **Backup / Exportação:** Backup JSON via SAF, exportação `.md` e **PDF (A4)**

## Recursos
- **Editor completo:** Markdown com desfazer/refazer, checklists interativos, desenho à mão vetorial e modelos de folha.
- **Organização:** pastas em lista com edição/exclusão confirmada, filtros rápidos (`Todos`, `Fixados` + dropdown), tags e Lixeira.
- **Privacidade:** bloqueio por PIN (SHA-256 com salt) e zero telemetria.
- **Interoperabilidade:** recebe textos e listas via `ACTION_SEND` vindos de Calculator, Clock, Tasks, SysInfo e Calendar.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:notes:testDebugUnitTest :apps:notes:assembleDebug
adb install -r "apps\notes\build\outputs\apk\debug\notes-debug.apk"
```
