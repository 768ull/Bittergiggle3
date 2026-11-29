# Bittergiggle for Android — 1.5.19

Aplicativo Android nativo do Bittergiggle, com arte estática, trilha sonora e menu de links do criador.

## Recursos

- A imagem estática e a música são extraídas durante a compilação e ficam dentro do APK. O aplicativo não precisa baixá-las da internet para exibi-las ou reproduzi-las.
- O botão 📷 abre um menu para salvar a arte original ou a versão com as cores invertidas, sem barras pretas ou controles, em `Pictures/Bittergiggle`.
- O botão ⏪ inverte o áudio e, por padrão, também a imagem principal. Em ⚙️ Configurações, você pode desligar a inversão da imagem sem alterar o áudio.
- O botão ⬇ oferece as músicas original/invertida e três vídeos MP4 offline: imagem normal + áudio original; imagem espelhada horizontalmente + áudio invertido; imagem normal + áudio invertido. Os vídeos já vêm dentro do APK, então baixá-los não exige internet.
- Os downloads de áudio continuam disponíveis como MP3 com metadados ID3 e capa incorporada: a original usa a capa de *Light Electronic* e a invertida usa a versão em negativo.
- Downloads de arquivos nas páginas são salvos em `Downloads/BG Download`, criada automaticamente no primeiro download. O aplicativo não pede permissão ao abrir; em Android 10 ou mais recente, o Gerenciador de Downloads grava nessa pasta sem acesso geral ao armazenamento. Em Android 6 a 9, a permissão só é explicada e solicitada quando a pessoa tenta salvar um arquivo. O cancelamento interrompe o download ativo; `EXCLUIR` remove o arquivo parcial ou concluído e também tira o item do histórico interno do Bittergiggle.
- Ao pressionar uma imagem por alguns instantes, abre uma tela própria do Bittergiggle com prévia e botões grandes `SALVAR IMAGEM` e `CANCELAR`; o salvamento não depende da janela padrão do Android.
- O botão `⬇` na barra do navegador mostra o andamento dos downloads e permite consultar os arquivos iniciados na sessão; downloads ativos têm `CANCELAR DOWNLOAD` e os itens concluídos, cancelados ou com falha têm
 `EXCLUIR`.
- Na lista de downloads, imagens abrem em tela cheia; vídeos abrem com controles de reprodução e áudios têm um player próprio com pausa e barra de avanço.
- Cada arquivo concluído oferece `COMPARTILHAR`; documentos e outros formatos podem ser encaminhados a aplicativos compatíveis para abrir.
- Não há botão separado para procurar mídia: o botão `⬇` continua sendo o único acesso à lista de downloads.
- Ao segurar um vídeo direto compatível, o Bittergiggle inicia o download; links diretos conhecidos de jogos e arquivos também podem ser baixados ao manter pressionado.
- Imagens, vídeos e áudios concluídos abrem no visualizador de tela cheia do aplicativo; documentos e outros formatos usam `COMPARTILHAR` ou a seleção de aplicativo compatível.
- Transmissões protegidas, HLS/DASH e URLs temporárias `blob:` não são baixadas como arquivos diretos.
- O botão de links abre um menu com as páginas e perfis oficiais de Fuchsia The Jellyfish.
- O botão separado `🌐`, abaixo do botão `🔗`, abre o navegador interno do Bittergiggle. Ele tem barra de endereço/pesquisa, voltar, avançar, página inicial do Google, atualizar, downloads e um botão `📘` logo abaixo do botão `🌐 Navegador` na tela principal, com instruções ilustradas por emojis. As páginas permanecem dentro do aplicativo usando o Android System WebView, baseado no Chromium; não tenta abrir o aplicativo Chrome por fora.
- As páginas do navegador interno abrem com Android WebView e AndroidX WebKit 1.15.0. Endereços HTTP/HTTPS podem ser digitados; texto sem aparência de domínio é pesquisado pelo Google. Arquivos iniciados por links de download são enviados ao Gerenciador de Downloads do Android.
- A trilha sonora continua tocando ao navegar pelos recursos da Web e ao abrir arquivos no visualizador interno; a perda de foco não causa pausa automática.
- O botão `⏸️` pausa manualmente e muda para `▶️`; ao retomar, volta para `⏸️`. A pausa manual fica apenas na memória da sessão, não entra no salvamento automático, e a mús
ica inicia novamente ao abrir o aplicativo.
- O botão independente `⏪` alterna entre a trilha normal e uma cópia realmente reproduzida de trás para frente. Ao trocar a direção, a nova faixa começa imediatamente, mesmo se a anterior estava pausada. Somente uma faixa fica ativa por vez. O áudio invertido é gerado durante a compilação pelo FFmpeg e fica dentro do APK, funcionando sem internet.
- As duas versões da trilha repetem em loop infinito e usam a velocidade escolhida no controle `⏱️`.
- Ao sair do aplicativo ou enviá-lo para segundo plano, tanto a faixa normal quanto a invertida são pausadas; ao voltar, a reprodução recomeça automaticamente, a menos que o usuário tenha pausado manualmente.
- O botão `⏪` não exibe mensagens ou notificações ao alternar: o indicador visual do botão mostra a direção selecionada.
- Controle de velocidade do áudio entre 0,5× e 2×, com a preferência salva no aparelho.
- A preferência de inverter a imagem junto com o áudio também fica salva no aparelho.

## Compatibilidade

O aplicativo mantém `minSdk 23`. A versão AndroidX WebKit 1.15.0 foi escolhida porque suporta API 23; a linha 1.16.0 e posteriores exige API 24.

## Compilação

A compilação está preparada no GitHub Actions em **Actions → Build Bittergiggle Android 1.5.19**. A execução é manual.

O workflow gera somente o APK de instalação direta. Não gera AAB e não exige credenciais da Google Play. Antes da primeira execução, configure os secrets descritos em [ACTIONS-SECRETS-SETUP.md](ACTIONS-SECRETS-SETUP.md).

O workflow confere os recursos de arte, música e metadados incluídos no APK, além da dependência AndroidX WebKit e da assinatura.

## Assinatura

O Bittergiggle3 usa uma chave nova, exclusiva deste repositório. A primeira instalação com essa chave não atualiza por cima das versões antigas assinadas com outra chave: será necessário desinstalar a instalação antiga antes, o que pode apagar dados locais. Depois da migração, mantenha a mesma chave em todas as compilações futura
s.

O arquivo P12 e a senha devem permanecer fora do repositório público e ser guardados em backup. Consulte [ACTIONS-SECRETS-SETUP.md](ACTIONS-SECRETS-SETUP.md).

## Versão

Android 1.5.19 — package name `com.bittergiggle.android`, versionCode 34.

O workflow prioriza o espelho Google Cloud Storage do Maven Central para evitar HTTP 429, mantém Maven Central como alternativa e repete erros temporários sem forçar a atualização de todo o cache. Ele valida o APK e suas assinaturas V1/V2/V3, gera o sidecar V4 `.idsig` e checksums, e pode publicar a Release após as validações.


## Versões para Windows e Linux

O mesmo repositório também contém a edição desktop, independente do aplicativo Android:

- **Windows 10 versão 1809 ou superior (x64):** instalador EXE, pacote MSI e ZIP portátil.
- **Linux (x86_64):** AppImage, DEB, RPM e TAR.GZ portátil.

A versão desktop 2.0.9 usa uma interface nativa, navegador Chromium interno, gerenciador de downloads, visualizador de mídia e controles de música original/invertida. Também oferece salvar arte normal/invertida e baixar os três vídeos: imagem normal + áudio original, imagem espelhada horizontalmente + áudio invertido e imagem normal + áudio invertido. Os downloads de áudio incluem metadados e capa incorporada. Consulte [DESKTOP_README.md](DESKTOP_README.md).

### Compilação desktop

A ação independente **Build Bittergiggle Desktop 2.0.9 for Windows and Linux** está em [Actions](https://github.com/768ull/Bittergiggle3/actions/workflows/build-desktop.yml). Ela pode ser iniciada manualmente em **Actions → Build Bittergiggle Desktop 2.0.9 for Windows and Linux → Run workflow**. A ação Android permanece separada em seu próprio workflow.


## Vídeo tour automático (MP4 1080p, 60 FPS)

O repositório contém um motor de vídeo próprio, em `scripts/video_engine/`, capaz de gerar um vídeo MP4 longo em português explicando e demonstrando o aplicativo, em Full HD (1920x1080) a 60 quadros por segundo.

O que o vídeo inclui:

*   Narração em português com voz neural natural (edge-tts; voz padrão `pt-BR-ThalitaNeural`, alternável para `pt-BR-FranciscoNeural` e outras vozes pt-BR).
*   Explicação da referência do projeto: o jogo Bittergiggle de Fuchsia The Jellyfish no itch.io, os ports de console (PS3, PSP, Vita) e os pacotes originais guardados no repositório, de onde saem a arte e a trilha (Cipher, de Kevin MacLeod).
*   Demonstração ao vivo: o workflow sobe um emulador Android real, instala o APK e grava a tela com `adb screenrecord` enquanto o motor pressiona os botões do aplicativo (inverter áudio, Configurações, velocidade, pausa, câmera, downloads, links e navegador).
*   Comparação entre o áudio normal e o invertido, com o formato de onda de cada um na tela.
*   A arte original, em negativo e espelhada, com movimento suave de câmera.
*   Trilha original como fundo sonoro discreto durante a narração.

### Como executar

A compilação é manual em **Actions → Build Bittergiggle Video Tour 1080p60 → Run workflow** (arquivo `.github/workflows/build-video.yml`).

Opções da execução manual:

*   **narrator_voice**: voz pt-BR da narração (padrão `pt-BR-ThalitaNeural`).
*   **music_bed_volume**: volume da trilha de fundo (padrão 0,10).
*   **skip_emulator**: gera o vídeo sem as demonstrações ao vivo, caso o emulador não seja desejado.
*   **publish_release**: publica o MP4 final como GitHub Release além do artifact.

O MP4 final e um resumo técnico (`video_summary.json`) ficam disponíveis como artifact da execução (`bittergiggle-tour-1080p60`).

### Detalhes técnicos

*   A narração usa edge-tts (voz neural natural) com fallback para gTTS e, em último caso, trechos silenciosos temporizados, para que o vídeo seja sempre gerado.
*   Cada demonstração é gravada com `adb screenrecord` em 1080x2340 e composta em um painel de telefone ao lado dos textos; falhas de automação nunca interrompem a geração do vídeo.
*   A composição usa FFmpeg: cartões de capítulo, `zoompan` na arte, `showwaves` na comparação de áudio e concatenação final padronizada em 1920x1080, 60 FPS, H.264 + AAC.
*   Para execução local: `python3 scripts/video_engine/build_video.py --repo-root . --apk app/build/outputs/apk/debug/app-debug.apk --out dist/bittergiggle_tour_1080p60.mp4` (requer FFmpeg, Pillow e o SDK Android com emulador).
