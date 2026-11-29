# Bittergiggle Web 1.1.4

Edição para navegador do Bittergiggle, atualizada para acompanhar os recursos recentes do aplicativo Android. O Web App é HTML, CSS e JavaScript estáticos; o PWA Android usa a mesma página publicada e mantém seu próprio botão nativo de orientação manual.

## Recursos

* Arte principal em tela cheia com moldura vermelha de alinhamento, acompanhando o tamanho real da imagem em retrato e paisagem.
* Quatro artes selecionáveis em 🧰 Ferramentas → 🖼️ Trocar imagem: original com os rostos divididos, braços abertos, close-up com fundo original e close-up com fundo preto. A preferência fica salva no navegador.
* 📷 salva a imagem atual, espelhada ou com a moldura vermelha desenhada no PNG. O toque longo na foto principal não abre menus; use o botão de câmera.
* ⏸️ e ⏪ controlam a trilha original/invertida; ⏱️ seleciona de 0,5× a 2,0×. 📊 mostra posição, duração, contagem até repetir e barra de progresso em tempo real.
* ⬇️ oferece os MP3 original/invertido e quatro combinações de vídeo offline. “Personalizar vídeo” permite escolher a arte normal/espelhada e o áudio original/invertido separadamente.
* 🧰 é o espaço para ferramentas extras. O progresso da música continua como botão próprio na tela inicial.
* 🚪 Recursos é o primeiro botão da própria barra horizontal. O emoji de porta abre e fecha os controles nessa mesma barra; o X continua reservado exclusivamente para sair do aplicativo.
* O dock acompanha a borda inferior da arte exibida, mantendo a mesma posição relativa em retrato e paisagem.
* O PWA Android mostra o controle de orientação com o emoji 🔄; a rotação manual continua alternando entre retrato e paisagem.
* O menu 🧰 Recursos inclui 📲 Instalar Web App, que chama a instalação nativa do navegador ou mostra as instruções para adicionar à tela inicial.
* 📘 tutorial dividido em oito partes, com diagramas médios, setas e instruções para os controles e recursos.
* 🌐 navegador de páginas dentro da interface, com voltar, avançar, página inicial, atualizar, abrir em nova aba e endereço/histórico recente salvos localmente.
* O PWA Android continua oferecendo rotação manual retrato/paisagem pelo botão nativo da sua barra superior. A tela web também se adapta ao redimensionamento.
* A trilha toca em loop quando o navegador permite autoplay; se houver bloqueio, o primeiro toque libera a reprodução.

## Contas e sessões no navegador

O Web App guarda localmente a última URL e o histórico curto do painel de navegador. Cookies, logins e senhas de sites externos são controlados pelo navegador hospedeiro e por cada site. Alguns serviços, inclusive o Google, bloqueiam login dentro de iframes; nesses casos, abra o site no navegador completo do aparelho para usar sua sessão e o gerenciador de senhas. O Web App não lê nem armazena senhas de contas.

## Assets

O workflow busca as três artes alternativas na branch `googlebook-support`, extrai a arte e as faixas a partir dos recursos de console e gera os arquivos web. As quatro combinações de vídeo são copiadas para `web/assets/` durante a compilação.

## Publicação

O workflow `.github/workflows/build-web.yml` cria o ZIP `Bittergiggle-Web-1.1.4.zip`, atualiza a release `web-v1.1.4` e publica o site no GitHub Pages, quando Pages está habilitado com a origem **GitHub Actions**.
