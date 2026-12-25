# KrillionApps Roadmap

Este documento registra os próximos marcos ideais de cada um dos 20 aplicativos da suíte KrillionApps, organizados em 5 ondas de implementação.

As decisões seguem a arquitetura local do projeto: Kotlin puro sempre que possível, armazenamento privado atômico, zero telemetria, zero novas dependências externas pesadas, UI em dropdowns sem rolagem horizontal (`krillion-unslop`), código em `en-US`, comentários em `pt-BR`, strings bilíngues (`pt-BR` / `en-US`) e Exportar/Importar centralizado dentro de Configurações.

---

## Onda 1: Ferramentas de Alto Impacto Offline (concluída)

- [x] **Calculator** (`:apps:calculator`): motor de matrizes e álgebra linear (`2x2` e `3x3`: soma, subtração, multiplicação, transposta, traço, determinante e inversa).
- [x] **Clock** (`:apps:clock`): exportação de voltas do cronômetro em CSV (via SAF `text/csv`, em Configurações).
- [x] **Notes** (`:apps:notes`): busca com suporte a regex (toggle dedicado ou `/regex/`) com contagem de ocorrências e validação segura.
- [x] **Messages** (`:apps:messages`): limpeza em 1 toque de conversas OTP antigas (> 24h) com arquivamento em lote.

---

## Onda 2: Produtividade e Organização (concluída)

- [x] **Tasks** (`:apps:tasks`):
  - [x] Parser de data em linguagem natural (`hoje`, `amanhã`, `em 3 dias`, `próxima sexta`, ISO `YYYY-MM-DD`).
  - [x] Estatísticas acumuladas de foco Pomodoro.
  - [x] Visão em quadro Kanban por status/prioridade (`KanbanEngine`).
  - [ ] Sincronização opcional CalDAV/Taskwarrior.
- [x] **Calendar** (`:apps:calendar`):
  - [x] Busca global entre ocorrências recorrentes (janela de 180 dias).
  - [x] Eventos com fuso horário independente (`TimelineGridEngine`).
  - [x] Grade de linha do tempo de 3 dias (`TimelineGridEngine`).
  - [ ] Sincronização local CalDAV/DAVx5.
- [x] **Phone / Contatos (legado fundido):**
  - [x] Os recursos de agenda do antigo Contacts foram integrados ao **Krillion Phone** (`:apps:phone`), incluindo integração de aniversários com **Krillion Calendar** e exportação `.ics`/`.vcf`.
  - [ ] Recorte de foto e Caller ID aprimorado no **Krillion Phone**.
  - [ ] Contatos privados criptografados.
  - [ ] Sincronização CardDAV.
- [x] **Manager** (`:apps:manager`):
  - [x] Retenção e limpeza de backups antigos (manter 2/app) e validação de slug de repositório customizado (`owner/repo`).
  - [x] Notificações de atualização em segundo plano (`JobScheduler` via `UpdateCheckJobService` e `UpdateScheduler`).
  - [ ] Backups automáticos agendados.
  - [ ] Instalação de split-APKs (`APKS`/`XAPK`).

---

## Onda 3: Sistema e Arquivos (concluída)

- [x] **Files** (`:apps:files`):
  - [x] Visualizador integrado de texto numerado e dump hexadecimal (`FileInspectorEngine`).
  - [x] Treemap visual de uso de disco (`StorageTreemapEngine`).
  - [ ] Suporte a arquivos `tar`/`gz`/`7z`/`rar`.
  - [ ] Clientes de rede SMB/SFTP/FTP/WebDAV e modo root.
- [x] **System Info** (`:apps:sysinfo`):
  - [x] Benchmark local de CPU (primos) e escrita/leitura sequencial em armazenamento (`LocalBenchmarkEngine`).
  - [x] Analisador de sinal Wi-Fi (`NetworkAnalyzerEngine`).
  - [ ] Overlay flutuante térmico e de frequências CPU/GPU.
  - [ ] Monitor de wakelocks e drenagem de bateria.
- [x] **App Manager** (`:apps:appmanager`):
  - [x] Snapshot e diff de versões e permissões entre atualizações (`PackageDiffEngine`).
  - [ ] Execução direta via Binder IPC do Shizuku (sem copiar/colar).
  - [ ] Extrator e assinador de APKs/split-APKs.
  - [ ] Firewall/AppOps e bloqueador de componentes por app.
- [x] **App Freezer** (`:apps:freezer`):
  - [x] Atalhos fixados na tela inicial para descongelar e abrir com 1 toque (`FreezerShortcutHelper`).
  - [ ] Execução nativa via Shizuku, Dhizuku e Device Owner sem root.
  - [ ] Timer automático de recongelamento após tela desligada via Accessibility/UsageStats.

---

## Onda 4: Mídia e Câmera (concluída)

- [x] **Music** (`:apps:music`):
  - [x] Playlists dinâmicas inteligentes (`Favoritas`, `Lossless/Hi-Res`, `Faixas longas 6m+`, `Tags editadas`).
  - [x] Barra visual de waveform em `Canvas` no `NowPlayingScreen`.
  - [x] Escrita in-place de tags em FLAC/MP3 (`AudioTagWriter`, com fallback local se Scoped Storage negar escrita).
  - [x] Dithering TPDF + Noise Shaping (`TpdfDither`), convolução FIR `.wav` (`FirConvolver`) e scanner local de ReplayGain (`ReplayGainScanner`).
  - [x] Driver USB Audio Class (UAC 1.0/2.0) direto em C++/NDK (`UsbAudioDriver` + `usbdevice_fs`) e DSD/DoP 24-bit (`DsdParser` + `KrillionNativeAudio`).
  - [x] Streaming LAN Subsonic/Navidrome (`SubsonicClient`, `format=raw`).
- [x] **Video** (`:apps:video`):
  - [x] Modo Picture-in-Picture (PiP) com ajuste seguro de proporção (`PipAspectHelper`).
  - [ ] Troca de múltiplas faixas de áudio e legendas embutidas.
  - [ ] Backend nativo libmpv/FFmpeg (MKV/HEVC/AV1/EAC3/DTS).
  - [ ] Streaming SMB/LAN.
- [x] **Gallery** (`:apps:gallery`):
  - [x] Detector de mídias potencialmente duplicadas por tamanho e resolução (`MediaDuplicateEngine`).
  - [x] Editor não destrutivo (corte, rotação e ajustes via `ImageEditorEngine`).
  - [x] Agrupamento de mídias com geotag GPS (`ImageEditorEngine.clusterByGps`).
  - [ ] Decodificação acelerada de RAW/AVIF/JXL.
- [x] **Camera** (`:apps:camera`):
  - [x] Controle manual de obturador (`SS`) e foco manual (`MF`) em dropdowns (`Camera2Controller`).
  - [ ] Captura RAW em DNG e focus peaking.
  - [ ] Modo scanner de QR e códigos de barras.
  - [x] Histograma ao vivo com alerta de clipping e perfis de vídeo (`HistogramAnalyzer` e `VideoProfilePreset`).

---

## Onda 5: Comunicação e Clima (concluída)

- [x] **Phone** (`:apps:phone`):
  - [x] Importação offline de lista comunitária de spam (`.txt`/`.csv` em Configurações via `SpamListCodec`).
  - [ ] Interface de chamada própria via `InCallService`.
  - [ ] Gravação local de chamadas (quando permitido pelo SO).
  - [ ] Suporte a contas VoIP/SIP.
- [x] **Email** (`:apps:email`):
  - [x] Caixa de entrada unificada multi-conta com filtro dropdown por conta e extração/exibição de badges de anexos MIME (`EmailAttachmentEngine`).
  - [ ] Push em segundo plano via IMAP IDLE.
  - [ ] Autenticação OAuth2/XOAUTH2.
  - [ ] Criptografia ponta a ponta OpenPGP/Autocrypt.
  - [ ] Compositor HTML rico com anexos e imagens inline.
- [x] **Weather** (`:apps:weather`):
  - [x] Card de alertas meteorológicos severos locais (UV extremo, vento forte, chuva, geada, calor e IQA ruim via `WeatherAlertEngine`).
  - [x] Fallback entre provedores (MET Norway via `MetNorwayClient`).
  - [x] Widgets na tela inicial (`WeatherWidgetProvider`).
  - [ ] Mapa radar interativo de chuva/vento.

---

## Evoluções adicionais de longo prazo

- **Calculator:** plots 2D/3D implícitos e polares, renderização LaTeX e modos de finanças/estatística.
- **Notes:** [x] visão em grafo dos wikilinks (`NoteGraphEngine`), notas de voz e sincronização local criptografada (WebDAV/Syncthing).
- **Clock:** volume crescente suave (fade-in) com desafios de matemática/QR e acompanhamento de ciclos de sono.
- **Messages:** anexos MMS e grupos, handler padrão completo de SMS e ponte criptografada.
- **Launcher (`:apps:launcher`):** [x] categorias automáticas Smart Launcher 5, zona do polegar, grade/dock/formatos Nova, pastas, gestos, ocultar/renomear e busca universal com matemática inline; [ ] suporte a icon packs externos e hospedagem de widgets `AppWidgetHost` na Home.
