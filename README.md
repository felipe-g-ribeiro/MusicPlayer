# Music Player

Player de música offline para Android, que toca os arquivos de áudio do próprio celular. Feito com Kotlin, Jetpack Compose e Media3.

## 📥 Download

**[Baixar o APK (versão 1.0)](https://github.com/felipe-g-ribeiro/MusicPlayer/releases/download/v1.0/MusicPlayer-1.0.apk)** · [Notas da versão](https://github.com/felipe-g-ribeiro/MusicPlayer/releases/tag/v1.0)

Requer Android 7.0 ou superior.

1. Baixe o APK no celular.
2. Abra o arquivo e, se o Android pedir, permita instalar apps dessa origem.
3. Abra o app e permita o acesso às músicas.

> Este é um APK para testes, distribuído fora da Play Store e assinado com uma chave de depuração do Android. O sistema pode exibir um aviso durante a instalação. Para instalar uma versão assinada com outra chave, será preciso desinstalar esta antes.

## 📱 Telas

| Músicas | Álbuns |
| :---: | :---: |
| <img src="docs/screenshots/musicas.png" width="280" alt="Lista de músicas com busca e mini-player"> | <img src="docs/screenshots/albuns.png" width="280" alt="Aba de álbuns"> |

| Dentro de um álbum | Tocando agora |
| :---: | :---: |
| <img src="docs/screenshots/album.png" width="280" alt="Músicas de um álbum com o botão Tocar tudo"> | <img src="docs/screenshots/tocando.png" width="280" alt="Tela Tocando agora com os controles"> |

<sub>Capturas feitas no emulador, com músicas e artistas fictícios.</sub>

## ✨ Funcionalidades

- Reprodução em segundo plano, com controles na notificação
- Abas de músicas, álbuns e artistas
- Reprodução de um único álbum ou artista
- Busca que ignora acentos e diferenças entre maiúsculas e minúsculas
- Aleatório e repetir (todas ou uma)
- Mini-player e tela "Tocando agora"
- Visual em gradiente azul-petróleo

## 🛠️ Como compilar

Abra o projeto no Android Studio e clique em **Run**, ou use o terminal:

```bash
./gradlew assembleDebug        # gera o APK de depuração
./gradlew testDebugUnitTest    # roda os testes unitários
```

No Windows (PowerShell), use `.\gradlew.bat` no lugar de `./gradlew`.
