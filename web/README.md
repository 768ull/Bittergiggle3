# Bittergiggle Web 1.0.0

Edição para navegador do Bittergiggle, criada a partir do Bittergiggle Android 1.5.19. Esta pasta adiciona uma nova edição ao repositório: nenhum arquivo anterior do Android, do desktop ou dos scripts foi removido ou alterado.

## Como funciona

*   O site é estático (HTML, CSS e JavaScript puro) e funciona em qualquer navegador moderno, no computador ou no celular.
*   A arte principal, a trilha sonora e todos os arquivos de download são extraídos dos mesmos pacotes de console originais usados pela edição Android, pelo mesmo script `scripts/extract_media.py`, durante o GitHub Actions. Nada é baixado da internet para exibir a arte ou tocar a música.
*   O workflow `.github/workflows/build-web.yml` executa a extração, gera as variações da arte (espelhada e em negativo), copia tudo para `web/assets/` e publica o site no GitHub Pages automaticamente.

## Recursos espelhados da versão Android

*   Arte estática em tela cheia, com a trilha sonora em loop infinito iniciada ao abrir a página.
*   Botão ⏪ alterna entre a trilha normal e a cópia realmente reproduzida de trás para frente (`bittergiggle_theme_reverse.mp3`, gerada na compilação). Ao trocar a direção, a nova faixa começa imediatamente, mesmo se a anterior estava pausada. Somente uma faixa fica ativa por vez.
*   Por padrão, o botão ⏪ também espelha a imagem principal horizontalmente; em ⚙️ Configurações, é possível desligar a inversão da imagem sem alterar o áudio. A preferência fica salva no navegador.
*   Botão ⏸️ pausa manualmente e muda para ▶️; a pausa manual fica apenas na memória da sessão e a música inicia novamente ao abrir a página (sujeita à política de reprodução automática do navegador).
*   Controle de velocidade ⏱️ entre 0,5× e 2,0×, com a preferência salva no navegador.
*   Botão 📷 abre um menu para salvar a arte original, a versão com as cores invertidas ou a espelhada, sem barras pretas ou controles.
*   Toque longo (ou clique com o botão direito) na arte abre uma prévia com botões grandes `SALVAR IMAGEM` e `CANCELAR`.
*   Botão ⬇️ oferece os dois MP3 com capa incorporada e os três vídeos MP4 offline; os arquivos são salvos na pasta de downloads do navegador e a lista da sessão registra o que foi iniciado.
*   Botão 🔗 abre o menu com as páginas e perfis oficiais de Fuchsia The Jellyfish, os mesmos do aplicativo Android.
*   Botão 🌐 abre o navegador interno, com barra de endereço/pesquisa (texto sem domínio é pesquisado no Google), voltar, avançar, página inicial do Google, atualizar e abrir em nova aba. O botão 📘, logo abaixo do 🌐, mostra o tutorial ilustrado.
*   Botão ✕ encerra com o mesmo escurecimento suave de 1,4 segundo do Android; a tela final oferece "Entrar novamente".

## Limitações conhecidas

*   Navegadores só permitem áudio automático depois de uma interação; se a música não começar sozinha, qualquer toque na página a inicia.
*   Alguns sites (incluindo o Google) proíbem ser exibidos dentro de outra página. O navegador interno mantém o botão ↗️ para abrir o endereço em uma nova aba nesses casos.

## Publicação

O workflow `build-web.yml` publica a edição no GitHub Pages. Na primeira execução, ative em **Settings → Pages → Build and deployment → Source: GitHub Actions**. O endereço do site aparece em **Settings → Pages** após a publicação.
