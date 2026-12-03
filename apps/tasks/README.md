<div align="center">

<img src="../../assets/icons/tasks.svg" alt="Krillion Tasks" width="88" />

# Krillion Tasks

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Gerenciador de tarefas e subtarefas **100% offline** com recorrência, listas e widget nativo na tela inicial.

</div>

- **Pacote:** `com.krillion.tasks`
- **Versão:** `0.1.0`
- **Permissões:** Zero permissões
- **Backup / Exportação:** Backup JSON via SAF e exportação Markdown

## Recursos
- **Organização:** listas personalizadas, prioridades (Baixa a Urgente), subtarefas e filtros rápidos (`Todas`, `Hoje`, `Pendentes` + tags).
- **Recorrência:** repetição Diária, Semanal e Mensal com criação automática da próxima tarefa ao concluir.
- **Widget nativo (`TasksWidgetProvider`):** exibe as próximas tarefas pendentes direto na tela inicial.
- **Interoperabilidade:** aceita listas via `ACTION_SEND` e exporta tarefas em Markdown para o **Notes**.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:tasks:testDebugUnitTest :apps:tasks:assembleDebug
adb install -r "apps\tasks\build\outputs\apk\debug\tasks-debug.apk"
```
