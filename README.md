# NeonTV — IPTV para Android (telemóvel e Android TV)

## Gerar o APK no GitHub
1. Cria um repositório novo no GitHub.
2. Envia todos estes ficheiros (incluindo a pasta `.github`).
3. Vai a **Actions** → "Build APK" (corre sozinho a cada envio, ou clica *Run workflow*).
4. Quando terminar (~5 min), abre a execução e descarrega **NeonTV-apk** em *Artifacts*.
5. Descompacta e instala o `.apk` no dispositivo (permite "fontes desconhecidas").

## Usar
Cola o link da tua lista M3U/M3U8 e carrega em **Carregar**. A lista fica guardada.
No leitor: cima/baixo ou CH+/CH− mudam de canal.

## Estabilidade
- ExoPlayer (Media3) com descodificação por hardware e fallback automático de descodificador
- Buffer de 15–60 s, religação automática até 5 vezes, regresso ao ponto ao vivo
- Suporte HLS, DASH, MPEG-TS e HTTP
