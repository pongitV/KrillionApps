<div align="center">

<img src="../../assets/icons/gallery.svg" alt="Krillion Gallery" width="88" />

# Krillion Gallery

<p><strong>Português (Brasil)</strong> | <a href="README.en.md">English (US)</a></p>

Galeria offline de fotos e vídeos com filtros editáveis, inspetor/removedor de metadados EXIF e GPS e cofre protegido por PIN.

</div>

- **Pacote:** `com.krillion.gallery`
- **Versão:** `0.1.0`
- **Permissões:** `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO` (opcional via SAF; zero acesso à rede)
- **Backup / Exportação:** Compartilhamento e gravação JPEG limpa sem metadados EXIF/GPS

## Recursos
- **Timeline, Álbuns e Filtros Editáveis:** grade rápida com zoom/rotação, álbuns por pasta, busca por FAB flutuante e dropdown de filtros editáveis (`type:image`, `tag:fav`, `rating:>=4`, `folder:`, `orient:`).
- **Privacidade EXIF e GPS:** leitor completo de EXIF (câmera, abertura, ISO, GPS) e recodificação limpa em JPEG antes de compartilhar ou salvar cópias.
- **Cofre Privado Local:** bloqueio por PIN com hash SHA-256 e salt armazenando mídias em diretório privado do app.

## Referência Ideal e Comparativo
- **Referência:** Aves Libre + Fossify Gallery + Ente
- **Já atendido:** visualizador offline com zoom, álbuns, tags/anotações, filtros editáveis por regra, inspeção/remoção de EXIF/GPS e cofre privado por PIN.
- **Próximos marcos ideais:** editor de fotos não destrutivo (corte, rotação e ajustes), visão em mapa de mídias com geotag, limpador perceptual de duplicadas/borradas e decodificação acelerada de RAW/AVIF/JXL.

## Testes e build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :apps:gallery:testDebugUnitTest :apps:gallery:assembleDebug
adb install -r "apks\debug\krillion-gallery-debug.apk"
```
