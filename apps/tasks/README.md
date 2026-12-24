<div align="center">

<img src="../../assets/icons/tasks.svg" alt="Krillion Tasks" width="88" />

# Krillion Tasks

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Gerenciador de tarefas e subtarefas offline com **cores semânticas por prioridade**, Matriz de Eisenhower, datas naturais, Pomodoro, recorrência e widget nativo.

</div>

- **Pacote:** `com.krillion.tasks`
- **Versão:** `0.1.1.A3`
- **Permissões:** Nenhuma
- **Backup / Exportação:** Backup JSON via SAF e exportação Markdown

## Recursos
- **Cores por Prioridade:** destaque semântico consistente (`Urgente` vermelho, `Alta` laranja, `Média` âmbar, `Baixa` verde) aplicado em Lista, Grade e Matriz de Eisenhower (quadro Kanban removido).
- **Subtarefas, NLP de Datas e Recorrência:** criação rápida com datas em linguagem natural, DatePicker, listas customizadas, repetição Diária/Semanal/Mensal/intervalo customizado e filtros editáveis em dropdown.
- **Matriz de Eisenhower e Pomodoro:** grade 2x2 de prioridades (Urgente/Importante) e modo foco Pomodoro integrado com estatísticas salvas por tarefa.
- **Widget Nativo e Interoperabilidade:** `TasksWidgetProvider` exibindo próximas tarefas na tela inicial, aceita listas via `ACTION_SEND` e exporta em Markdown para o **Notes**.

## Referência Ideal e Comparativo
- **Referência:** Tasks.org + Todoist + TickTick
- **Já atendido:** cores semânticas por prioridade (Lista/Grade/Eisenhower), subtarefas, NLP de datas, Pomodoro com estatísticas, recorrência, filtros editáveis, grade customizável e widget nativo.
- **Próximos marcos ideais:** sincronização CalDAV/Taskwarrior e lembretes persistentes avançados.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:tasks:testDebugUnitTest :apps:tasks:assembleDebug
adb install -r "apks\debug\krillion-tasks-debug.apk"
```
