# Bittergiggle — Android, Googlebook, Windows e Linux

## Downloads nas versões oficiais

- **Android / Google TV / Android TV / Googlebook — APK 1.5.40:** [abrir versão e baixar APK](https://github.com/768ull/Bittergiggle3/releases/tag/v1.5.40)
- **Googlebook Linux — 2.1.0:** [abrir versão e baixar DEB/TAR.GZ para x86_64 e ARM64](https://github.com/768ull/Bittergiggle3/releases/tag/googlebook-linux-v2.1.0)
- **Windows e Linux desktop — 2.1.0:** [abrir versão desktop](https://github.com/768ull/Bittergiggle3/releases/tag/desktop-v2.1.0)
- **Xbox One padrão/S/X e Xbox Series S/X — Developer Mode 1.0.0 Preview:** [pacote UWP x64 e certificado](https://github.com/768ull/Bittergiggle3/releases/tag/xbox-devmode-v1.0.0-preview)

Aplicativo Android nativo do Bittergiggle, com arte estática, trilha sonora e menu de links do criador.

## Recursos

- A versão 1.5.40 recompila as bibliotecas nativas SoundTouch de 64 bits com alinhamento ELF de 16 KB e mantém todas as bibliotecas JNI sem compressão, alinhadas no APK universal. Isso permite carregar a biblioteca ARM64/x86_64 tanto em dispositivos com páginas de 4 KB quanto de 16 KB; a compilação confere arquitetura, segmentos ELF e alinhamento ZIP antes da publicação.

- O modo de cores DVD calcula as tonalidades no próprio APK usando `android.graphics.Color.HSVToColor(float[])`. O espaçamento pelo ângulo áureo e as variações de saturação/brilho geram uma sequência extensa de cores sem carregar um arquivo de paleta e sem conexão à internet. Como a saída é RGB digital, valores iguais podem eventualmente reaparecer, mas a animação nunca esgota uma lista de cores predefinida.

- A imagem estática e a música são extraídas durante a compilação e ficam dentro do APK. O aplicativo não precisa baixá-las da internet para exibi-las ou reproduzi-las.
- Em 🧰 Recursos, a opção `📀 BITTER GIGGLE DVD` abre um protetor de tela em fundo preto: somente o letreiro vetorial branco, com contracantos transparentes, quica continuamente nas bordas e recebe uma nova tonalidade em cada colisão por geração HSV nativa do Android (`Color.HSVToColor`). Não há arquivo de paleta nem internet; o gerador continua além de 100 colisões e não depende de uma lista fixa.
- O botão 📷 abre um menu para salvar a arte original ou a versão com as cores invertidas, sem barras pretas ou controles, em `Pictures/Bittergiggle`.
- O botão ⏪ inverte o áudio e, por padrão, também a imagem principal. Em ⚙️ Configurações, você pode desligar a inversão da imagem sem alterar o áudio.
- O botão ⬇ oferece as músicas original/invertida e quatro vídeos MP4 offline, todos incluídos no APK: imagem normal + áudio original; imagem normal + áudio invertido; imagem espelhada horizontalmente + áudio original; imagem espelhada horizontalmente + áudio invertido.
- A opção **PERSONALIZAR VÍDEO** permite escolher independentemente a orientação da imagem (normal ou espelhada horizontalmente) e a direção do áudio (original ou reproduzido de trás para frente). O download usa a combinação selecionada; não há conversão nem necessidade de internet no aparelho.
- Os downloads de áudio continuam disponíveis como MP3 com metadados ID3 e capa incorporada: a original usa a capa de *Light Electronic* e a invertida usa a versão em negativo.
- Downloads de arquivos nas páginas são salvos em `Downloads/BG Download`, criada automaticamente no primeiro download. O aplicativo não pede permissão ao abrir; em Android 10 ou mais recente, o Gerenciador de Downloads grava nessa pasta sem acesso geral ao armazenamento. Em Android 6 a 9, a permissão só é explicada e solicitada quando a pessoa tenta salvar um arquivo. O cancelamento interrompe o download ativo; `EXCLUIR` remove o arquivo parcial ou concluído e também tira o item do histórico interno do Bittergiggle.
- Ao pressionar uma imagem por alguns instantes, abre uma tela própria do Bittergiggle com prévia e botões grandes `SALVAR IMAGEM` e `CANCELAR`; o salvamento não depende da janela padrão do Android.
- O botão `⬇` na barra do navegador mostra o andamento dos downloads e permite consultar os arquivos iniciados na sessão; downloads ativos têm `CANCELAR DOWNLOAD` e os itens concluídos, cancelados ou com falha têm `EXCLUIR`.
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
- O botão `⏸️` pausa manualmente e muda para `▶️`; ao retomar, volta para `⏸️`. A pausa manual fica apenas na memória da sessão, não entra no salvamento automático, e a música inicia novamente ao abrir o aplicativo.
- O antigo botão `⏪` agora é o menu `🎭 Efeitos de áudio`. Ele contém os efeitos do PDF: 47 efeitos de voz, além de `Normal` e `Para trás`, e oito estilos musicais em seção separada.
- Os perfis são processados a partir da trilha original no próprio aparelho, sem incluir uma gravação diferente por efeito no APK. O código JNI e o motor SoundTouch 2.4.1 ficam incorporados em `app/src/main/cpp` e são compilados localmente pelo NDK/CMake para ARM64, ARMv7 e x86; a compilação não depende de baixar o AAR pelo JitPack. Filtros DSP próprios do Bittergiggle complementam robô, eco, telefone, rádio, megafone, vocoder, 8-bit, água, tremolo, flanger, distorção e outros timbres.
- A prévia dos efeitos é aplicada em tempo real ao mesmo MediaPlayer já aberto: a troca de perfil não codifica AAC, não exibe barra de carregamento e não cria uma segunda faixa. Tom e ritmo usam PlaybackParams do Android, e os perfis ativam processadores nativos de equalização, graves, reverberação e espacialização quando compatíveis com o aparelho. Os downloads inteligentes e tradicionais continuam renderizando o arquivo final com SoundTouch e DSP local. `Para trás` permanece como opção especial: reproduz o áudio invertido e é a única que também pode espelhar a imagem.
- O botão `⬇️` agora separa `🧠 DOWNLOAD INTELIGENTE` dos downloads tradicionais. Os tradicionais continuam usando os arquivos pré-gerados e permanecem disponíveis sem alterações.
- A imagem inteligente exporta a arte atualmente selecionada em 🧰 Ferramentas, aplica o espelhamento que está ativo e inclui a moldura vermelha somente quando ela está ligada em ⚙️ Configurações. O PNG é salvo em `Pictures/Bittergiggle`.
- O áudio inteligente usa o efeito selecionado no menu `🎭` (ou `Para trás`) e a velocidade atual de 0,5× a 2×. O app processa a trilha no próprio aparelho e salva um M4A em `Downloads/Bittergiggle`.
- O vídeo inteligente renderiza um MP4 com a arte selecionada, a moldura, o espelhamento quando `Para trás` está ativo, o efeito de voz/estilo musical selecionado e a velocidade escolhida. O processamento ocorre localmente.
- Os downloads tradicionais continuam preservando os arquivos pré-gerados originais e os quatro MP4; também incluem `ÁUDIO COM EFEITO ATUAL` e `VÍDEO COM EFEITO ATUAL`, que geram M4A/MP4 com o perfil escolhido.
- Em 🧰 Ferramentas, escolha a cor da moldura entre as sete cores do arco-íris e opções extras (ciano, rosa e branco); a escolha fica salva e também é usada nas exportações de imagem/vídeo. Em ⚙️ Configurações, `🔁 Repetição da música` liga/desliga o loop e salva a escolha no aparelho. A preferência vale para a faixa original e a invertida; quando desligada, cada faixa toca uma vez e para no fim.
- O botão `📊 Media Player` inclui `REINICIAR ÁUDIO`, para voltar a faixa selecionada ao início sob comando, e o painel de progresso continua disponível mesmo com a repetição desligada. Nessa situação, somente o contador `REPETE EM` e a explicação de reinício automático desaparecem; a barra, o tempo decorrido e a duração permanecem. A música toca uma vez e para no fim.
- Ao reativar a repetição depois do fim da música, a faixa recomeça e volta a repetir.
- Ao sair do aplicativo ou enviá-lo para segundo plano, tanto a faixa normal quanto a invertida são pausadas; ao voltar, a reprodução recomeça automaticamente, a menos que o usuário tenha pausado manualmente.
- O botão `⏪` não exibe mensagens ou notificações ao alternar: o indicador visual do botão mostra a direção selecionada.
- Controle de velocidade do áudio entre 0,5× e 2×, com a preferência salva no aparelho.
- A preferência de inverter a imagem junto com o áudio também fica salva no aparelho.

## Google TV e Android TV

A versão Android 1.5.40 também anuncia compatibilidade com o launcher de Android TV/Google TV. Na televisão, os controles são maiores, recebem rótulos e têm foco destacado. A navegação foi preparada para o direcional (cima, baixo, esquerda e direita), OK/Enter e Voltar, sem exigir touchscreen.

Para usar o telefone como controle, abra o app oficial [Google TV](https://play.google.com/store/apps/details?id=com.google.android.videos), toque em **TVs próximas** ou **Controle remoto**, selecione a televisão e informe o código exibido na tela. O telefone e a TV precisam estar na mesma rede Wi-Fi. O teclado do telefone permite digitar quando a barra de endereço do navegador do Bittergiggle estiver selecionada. Consulte a [ajuda oficial do Google](https://support.google.com/googletv/answer/11136134?hl=pt-BR).

## Googlebook

O APK Android 1.5.40 também é a versão compatível com Googlebook: o sistema executa apps Android nativamente, então não existe um formato APK separado. Esta compilação adapta a janela para redimensionamento, mantém a experiência horizontal nos telefones, libera rotação e janelas grandes, aumenta as áreas clicáveis e acrescenta suporte explícito a teclado, mouse, trackpad e toque.

Controles de computador:
- **Espaço:** pausar/retomar a música.
- **R:** alternar áudio original/invertido.
- **Ctrl+L:** selecionar a barra de endereço do navegador interno.
- **Ctrl+D:** abrir o painel de downloads.
- **Esc:** voltar ou fechar o painel atual.
- **Tab / Enter:** navegar e ativar os botões.
- Clique com o botão direito ou mantenha a arte pressionada para abrir as opções de imagem.

O mesmo APK continua sendo o pacote Android para telefones e tablets. Não há uma segunda chave de assinatura nem uma variante duplicada para Googlebook.

O projeto inclui a ponte JNI baseada no código aberto VoiceChanger (Apache 2.0) e os fontes do SoundTouch 2.4.1 (LGPL 2.1); ambos são compilados localmente com NDK/CMake. Os avisos e textos das licenças estão em `THIRD-PARTY-NOTICES.md` e `licenses/`.

## Compatibilidade

O aplicativo mantém `minSdk 23`. A versão AndroidX WebKit 1.15.0 foi escolhida porque suporta API 23; a linha 1.16.0 e posteriores exige API 24.

## Compilação

A compilação é iniciada automaticamente quando a branch `googlebook-support` recebe atualizações; o workflow também permanece disponível para execução manual em **Actions → Build Bittergiggle Android, TV and Googlebook 1.5.40**.

O workflow gera somente o APK de instalação direta. Não gera AAB e não exige credenciais da Google Play. Antes da primeira execução, configure os secrets descritos em [ACTIONS-SECRETS-SETUP.md](ACTIONS-SECRETS-SETUP.md).

O workflow confere os recursos de arte, música e metadados incluídos no APK, além da dependência AndroidX WebKit e da assinatura.

## Assinatura

O Bittergiggle3 usa uma chave nova, exclusiva deste repositório. A primeira instalação com essa chave não atualiza por cima das versões antigas assinadas com outra chave: será necessário desinstalar a instalação antiga antes, o que pode apagar dados locais. Depois da migração, mantenha a mesma chave em todas as compilações futuras.

O arquivo P12 e a senha devem permanecer fora do repositório público e ser guardados em backup. Consulte [ACTIONS-SECRETS-SETUP.md](ACTIONS-SECRETS-SETUP.md).

## Versão

Android 1.5.40 — package name `com.bittergiggle.android`, versionCode 61.

O workflow prioriza o espelho Google Cloud Storage do Maven Central para evitar HTTP 429, mantém Maven Central como alternativa e repete erros temporários sem forçar a atualização de todo o cache. Ele valida o APK e suas assinaturas V1/V2/V3, gera o sidecar V4 `.idsig` e checksums e valida a instalação tanto no Android 14 quanto em um emulador Android 15 com páginas de memória de 16 KB. A Release pública disponibiliza somente o arquivo instalável `.apk`; o `.apk.idsig` fica nos artefatos e na documentação, pois não é um aplicativo e não deve ser instalado separadamente.


## Versões para Windows e Linux

O mesmo repositório também contém a edição desktop, independente do aplicativo Android:

- **Windows 10 versão 1809 ou superior (x64):** instalador EXE, pacote MSI e ZIP portátil.
- **Linux desktop tradicional (x86_64):** AppImage, DEB, RPM e TAR.GZ portátil.
- **Googlebook Linux:** DEB e TAR.GZ portáteis para x86_64/amd64 e ARM64/aarch64, publicados em uma versão própria.

A versão desktop 2.1.0 usa uma interface nativa, navegador Chromium interno, gerenciador de downloads, visualizador de mídia e controles de música original/invertida. Também oferece salvar arte normal/espelhada e baixar quatro vídeos offline, cobrindo todas as combinações de imagem normal/espelhada e áudio original/invertido. O menu **PERSONALIZAR VÍDEO** permite escolher a imagem e o áudio separadamente. Os downloads de áudio incluem metadados e capa incorporada. Consulte [DESKTOP_README.md](DESKTOP_README.md).

### Compilação desktop

A ação independente **Build Bittergiggle Desktop 2.1.0 for Windows and Linux** está em [Actions](https://github.com/768ull/Bittergiggle3/actions/workflows/build-desktop.yml). Ela pode ser iniciada manualmente em **Actions → Build Bittergiggle Desktop 2.0.9 for Windows and Linux → Run workflow**.

### Pacotes Linux para Googlebook

A edição Linux preparada para o Terminal do Googlebook tem uma ação própria: [Build Bittergiggle Linux for Googlebook](https://github.com/768ull/Bittergiggle3/actions/workflows/build-googlebook-linux.yml). Ela compila o aplicativo nativamente para **x86_64/amd64** e **ARM64/aarch64**, produzindo um pacote Debian `.deb` e um arquivo portátil `.tar.gz` para cada arquitetura. Depois de uma compilação bem-sucedida na branch `googlebook-support`, os quatro arquivos são publicados automaticamente na [versão Googlebook Linux 2.1.0](https://github.com/768ull/Bittergiggle3/releases/tag/googlebook-linux-v2.1.0). Consulte [GOOGLEBOOK-LINUX.md](GOOGLEBOOK-LINUX.md) para identificar a arquitetura, instalar e iniciar o aplicativo na VM Debian.


## Xbox Developer Mode

A edição Xbox é um aplicativo UWP x64 separado, destinado à família de dispositivos `Windows.Xbox`. O mesmo pacote foi preparado para Xbox One original, Xbox One S, Xbox One X, Xbox Series S e Xbox Series X, com navegação pelo controle, navegador interno, áudio, imagens, downloads e os quatro vídeos offline com personalização independente.

A instalação é feita em Developer Mode por meio do Xbox Device Portal, usando o `.appx` e o certificado público incluído no pacote. Esta edição não é um instalador EXE de Windows, não modifica o console e não é uma publicação da Microsoft Store. Consulte [xbox/README.md](xbox/README.md) para ativar o Developer Mode e instalar o pacote.

O teste de compilação do GitHub Actions verifica o pacote UWP e a assinatura. O funcionamento no hardware ainda precisa ser confirmado em um console físico.
