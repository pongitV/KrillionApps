<div align="center">

<img src="../../assets/icons/gallery.svg" alt="Krillion Gallery" width="88" />

# Krillion Gallery

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Galeria offline de fotos e vídeos com timeline unificada, capas de álbum em mosaico 4 fotos, editor **Photo Studio**, remoção EXIF/GPS e cofre por PIN.

</div>

- **Pacote:** `com.krillion.gallery`
- **Versão:** `0.1.1.J`
- **Permissões:** `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO` e `READ_MEDIA_VISUAL_USER_SELECTED` (zero acesso à rede)
- **Backup / Exportação:** Compartilhamento e gravação JPEG limpa sem metadados EXIF/GPS

## Recursos
- **Timeline Unificada e Álbuns 4x4:** exibe fotos e vídeos ordenados do mais recente ao mais antigo, ícone de play apenas em capas de vídeo, capas de álbum mostrando as primeiras 4 mídias e navegação por grade customizável.
- **Visualizador com Zoom Travado e Swipe:** zoom in/out com limites presos à imagem (sem escapar para fundo preto) e deslize horizontal fluido entre fotos e vídeos.
- **Editor Photo Studio Completo:** sobreposição de imagem sobre imagem, recorte limpo sem fundo xadrez, borracha de fundo, rotação e ajustes interativos não destrutivos.
- **Privacidade EXIF/GPS e Cofre:** ícones visíveis no tema escuro, remoção de EXIF/GPS ao compartilhar e cofre local por PIN (limpeza de duplicatas centralizada no **Krillion Cleaner**).

## Referência Ideal e Comparativo
- **Referência:** Aves Libre + Fossify Gallery + Ente
- **Já atendido:** timeline unificada fotos/vídeos, capas de álbum 4x4, zoom travado, swipe horizontal, editor Photo Studio completo, filtros editáveis, remoção EXIF/GPS e cofre por PIN.
- **Próximos marcos ideais:** mapa interativo offline de geotags e decodificação acelerada de RAW/AVIF/JXL.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:gallery:testDebugUnitTest :apps:gallery:assembleDebug
adb install -r "apks\debug\krillion-gallery-debug.apk"
```
