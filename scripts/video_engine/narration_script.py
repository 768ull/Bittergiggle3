"""Full Portuguese (pt-BR) narration script for the Bittergiggle video tour.

Each segment is rendered as a chapter of the final MP4 (1080p, 60 FPS).

Segment fields:
  id         stable identifier, also used to match recorded emulator demos
  kind       title | text | art | art_inverted | art_mirrored | audio_listen |
             audio_compare | demo | outro
  chapter    small chapter label drawn on screen
  heading    on-screen heading (kept emoji-free so system fonts render it)
  lines      bullet lines shown on text slides
  narration  one narration string (spoken at t=0.8 s), OR
  parts      list of {"anchor"/"at", "text"} for precisely timed narration.
             Anchors are resolved by the composer (used by audio_compare).
"""

from __future__ import annotations


SEGMENTS = [
    {
        "id": "intro",
        "kind": "title",
        "chapter": "Abertura",
        "heading": "Bittergiggle para Android",
        "subheading": "Tour completo do aplicativo | 1080p, 60 FPS",
        "narration": (
            "Olá, e seja muito bem-vindo a este tour completo pelo Bittergiggle para Android. "
            "Nos próximos minutos, vamos percorrer o aplicativo de ponta a ponta: você vai descobrir "
            "de onde veio a referência para criar a versão Android, como o repositório transforma "
            "pacotes originais de console em um aplicativo moderno, e como funciona cada recurso na "
            "prática. Nós vamos abrir o aplicativo dentro de um emulador Android real, pressionar os "
            "mesmos botões que você pressionaria no seu aparelho, comparar o áudio normal com o áudio "
            "invertido, exibir as imagens nas suas três versões e testar os recursos ao vivo. Este "
            "vídeo foi gerado automaticamente pelo próprio repositório, em Full HD, com sessenta "
            "quadros por segundo. Vamos começar."
        ),
    },
    {
        "id": "referencia",
        "kind": "text",
        "chapter": "Capítulo 1",
        "heading": "A referência: Bittergiggle nos consoles",
        "lines": [
            "Bittergiggle é um jogo do criador Fuchsia The Jellyfish, no itch.io",
            "Ganhou versões para PlayStation 3, PSP e PlayStation Vita",
            "O menu de links do aplicativo guarda os devlogs oficiais do criador",
            "A versão Android segue a mesma arte, a mesma trilha e o mesmo espírito",
        ],
        "narration": (
            "A história começa fora do Android. Bittergiggle é um jogo do criador Fuchsia The "
            "Jellyfish, publicado na plataforma itch.io, e que ganhou versões para consoles: "
            "PlayStation 3, PSP e PlayStation Vita. No menu de links do aplicativo estão guardadas as "
            "páginas oficiais do criador, incluindo o devlog em que ele conta, em detalhes, como o "
            "Bittergiggle chegou ao PS3. Foi dessa linhagem de ports para console que nasceu a "
            "referência para a versão Android: manter a mesma arte, a mesma trilha e o mesmo espírito, "
            "mas em um aplicativo nativo, moderno, feito para caber no bolso."
        ),
    },
    {
        "id": "pacotes",
        "kind": "text",
        "chapter": "Capítulo 1",
        "heading": "Os pacotes originais, dentro do repositório",
        "lines": [
            "Quatro pacotes originais vivem no repositório: WAD, ZIP de PSP, VPK de Vita e PKG de PS3",
            "A arte estática e a trilha são extraídas desses pacotes",
            "A música é a faixa Cipher, de Kevin MacLeod, do álbum Light Electronic",
            "Os MP3 de download carregam metadados ID3 e a capa incorporada",
        ],
        "narration": (
            "Os quatro pacotes originais estão guardados no próprio repositório: o arquivo WAD, o "
            "pacote ZIP da versão de PSP, o arquivo VPK do PlayStation Vita e o PKG do PlayStation 3. "
            "São deles que o aplicativo extrai a arte estática e a trilha sonora. A música é a faixa "
            "Cipher, de Kevin MacLeod, do álbum Light Electronic, e os downloads em MP3 carregam "
            "metadados e a capa incorporada. Nada é baixado da internet durante o uso: toda a mídia é "
            "preparada durante a compilação e fica embutida dentro do APK."
        ),
    },
    {
        "id": "extracao",
        "kind": "text",
        "chapter": "Capítulo 1",
        "heading": "Da fonte ao APK",
        "lines": [
            "Scripts Python varrem os pacotes e reconhecem mídia pelo conteúdo",
            "As melhores candidatas viram recursos do aplicativo",
            "O FFmpeg gera o áudio invertido e três vídeos MP4 na compilação",
            "O APK nasce com toda a mídia dentro dele, pronto para uso sem internet",
        ],
        "narration": (
            "Na prática, um conjunto de scripts Python varre os quatro pacotes em busca de imagens e "
            "áudios, reconhecendo cada formato pelo conteúdo, e não apenas pela extensão de arquivo. "
            "As melhores candidatas são convertidas, invertidas e empacotadas como recursos do "
            "aplicativo. O FFmpeg entra em cena para gerar, ainda na compilação, o áudio invertido e "
            "três vídeos MP4 offline: imagem normal com áudio original, imagem espelhada com áudio "
            "invertido, e imagem normal com áudio invertido. Ou seja: quando o APK é construído, ele "
            "já nasce com toda a mídia dentro dele, pronto para funcionar sem internet."
        ),
    },
    {
        "id": "arte_normal",
        "kind": "art",
        "chapter": "Capítulo 2",
        "heading": "A arte original",
        "narration": (
            "Este é o coração visual do Bittergiggle: a arte estática que recebe você ao abrir o "
            "aplicativo. Ela é exibida sem barras pretas e sem controles, e acompanha a trilha sonora "
            "em loop infinito. É essa mesma arte, nas suas variações, que o aplicativo permite salvar "
            "e compartilhar, como você vai ver nos próximos capítulos."
        ),
    },
    {
        "id": "demo_open",
        "kind": "demo",
        "demo": "demo_open",
        "chapter": "Capítulo 2",
        "heading": "Primeira inicialização, ao vivo no emulador",
        "narration": (
            "Agora vamos ao emulador. Veja a inicialização do aplicativo em um Android real: a arte "
            "ocupa a tela, a trilha começa a tocar imediatamente, e a barra inferior concentra todos "
            "os controles. Cada botão que aparece aqui será demonstrado nos próximos capítulos, um "
            "por um, exatamente na ordem em que você os usaria no dia a dia."
        ),
    },
    {
        "id": "audio_normal",
        "kind": "audio_listen",
        "chapter": "Capítulo 3",
        "heading": "A trilha original: Cipher, de Kevin MacLeod",
        "narration": (
            "Antes de inverter qualquer coisa, ouça um trecho da trilha original. Esta é a direção "
            "pensada pelo compositor: a faixa Cipher, de Kevin MacLeod, tocando exatamente como foi "
            "composta. Guarde este som; na sequência, você vai ouvir a versão invertida."
        ),
    },
    {
        "id": "demo_reverse",
        "kind": "demo",
        "demo": "demo_reverse",
        "chapter": "Capítulo 3",
        "heading": "O botão de inverter o áudio",
        "narration": (
            "Este é o botão de inverter. Ao tocá-lo, a trilha sonora passa a ser reproduzida de trás "
            "para frente, e a imagem principal é invertida junto, por padrão. A troca é imediata: a "
            "nova faixa começa no instante do toque, mesmo que a anterior estivesse pausada. Somente "
            "uma faixa fica ativa por vez, e o próprio indicador visual do botão mostra qual direção "
            "está selecionada, sem exibir mensagens ou notificações."
        ),
    },
    {
        "id": "audio_compare",
        "kind": "audio_compare",
        "chapter": "Capítulo 3",
        "heading": "Normal contra invertida, lado a lado",
        "parts": [
            {"anchor": "intro", "text": "Vamos comparar as duas direções da trilha, com o formato de onda de cada uma na tela. Primeiro, o trecho original."},
            {"anchor": "after_first", "text": "Agora, o mesmo trecho, reproduzido de trás para frente. Repare como a inversão muda completamente a atmosfera da música, sem alterar uma única nota da composição."},
            {"anchor": "outro", "text": "As duas versões fazem parte do aplicativo: ambas repetem em loop infinito, respeitam o controle de velocidade, e ficam guardadas dentro do APK."},
        ],
    },
    {
        "id": "arte_invertida",
        "kind": "art_inverted",
        "chapter": "Capítulo 4",
        "heading": "A arte em negativo",
        "narration": (
            "Quando o áudio é invertido, a imagem principal acompanha: o aplicativo exibe a versão em "
            "negativo da arte, como você vê agora. Essa combinação entre o som ao contrário e as cores "
            "invertidas é a assinatura do Bittergiggle. E, nas Configurações, é possível desligar a "
            "inversão da imagem e manter apenas o áudio invertido, se você preferir."
        ),
    },
    {
        "id": "demo_settings",
        "kind": "demo",
        "demo": "demo_settings",
        "chapter": "Capítulo 4",
        "heading": "Configurações: inverter só o áudio",
        "narration": (
            "Na tela de Configurações, você controla se a imagem principal deve ser invertida junto "
            "com o áudio. Desligando essa opção, o som continua tocando de trás para frente, mas a "
            "arte volta ao normal. Essa preferência, assim como as demais, fica salva no próprio "
            "aparelho, e permanece de uma sessão para a outra."
        ),
    },
    {
        "id": "velocidade",
        "kind": "text",
        "chapter": "Capítulo 5",
        "heading": "Velocidade, pausa e segundo plano",
        "lines": [
            "Controle de velocidade de 0,5 a 2 vezes, com a preferência salva no aparelho",
            "As duas direções da trilha repetem em loop infinito na velocidade escolhida",
            "O botão de pausa alterna entre pausar e retomar na mesma sessão",
            "Ao sair do aplicativo, a música pausa e retoma automaticamente ao voltar",
        ],
        "narration": (
            "O controle de velocidade permite tocar a trilha de zero vírgula cinco até duas vezes a "
            "velocidade normal, e a preferência escolhida fica salva no aparelho. As duas direções da "
            "trilha, normal e invertida, repetem em loop infinito nessa velocidade. O botão de pausa "
            "alterna entre pausar e retomar, e fica apenas na memória da sessão: ao sair do "
            "aplicativo ou enviá-lo para o segundo plano, a música pausa, e ao voltar, a reprodução "
            "recomeça automaticamente, a menos que você tenha pausado manualmente."
        ),
    },
    {
        "id": "demo_speed_pause",
        "kind": "demo",
        "demo": "demo_speed_pause",
        "chapter": "Capítulo 5",
        "heading": "Velocidade e pausa, ao vivo",
        "narration": (
            "Veja o controle de velocidade em ação, abrindo o seletor e escolhendo um novo ritmo para "
            "a trilha. Na sequência, o botão de pausa: um toque interrompe a música, o botão muda para "
            "o estado de reprodução, e um segundo toque traz a trilha de volta, exatamente de onde "
            "ela parou."
        ),
    },
    {
        "id": "salvar_arte",
        "kind": "text",
        "chapter": "Capítulo 6",
        "heading": "Salvar a arte em Pictures/Bittergiggle",
        "lines": [
            "O menu da câmera salva a arte original ou a versão em negativo",
            "As imagens são salvas sem barras pretas e sem controles",
            "Manter o dedo sobre uma imagem abre a tela própria do Bittergiggle",
            "Botões grandes: SALVAR IMAGEM e CANCELAR, sem depender da janela padrão",
        ],
        "narration": (
            "O menu da câmera permite salvar a arte original ou a versão com as cores invertidas, sem "
            "barras pretas e sem controles, direto na pasta Pictures, dentro de Bittergiggle. Além "
            "disso, ao manter o dedo pressionado sobre uma imagem, o aplicativo abre uma tela própria "
            "do Bittergiggle, com prévia e botões grandes de salvar imagem e cancelar; o salvamento "
            "não depende da janela padrão do Android."
        ),
    },
    {
        "id": "demo_camera",
        "kind": "demo",
        "demo": "demo_camera",
        "chapter": "Capítulo 6",
        "heading": "O menu da câmera, ao vivo",
        "narration": (
            "Agora, o menu da câmera em funcionamento. Ele oferece as duas versões da arte, prontas "
            "para serem salvas na galeria. A imagem salva sai limpa, sem elementos de interface, "
            "exatamente como ela aparece por trás dos controles do aplicativo."
        ),
    },
    {
        "id": "downloads",
        "kind": "text",
        "chapter": "Capítulo 7",
        "heading": "Downloads: áudios, vídeos e gerenciador",
        "lines": [
            "MP3 da trilha original e invertida, com capa e metadados ID3",
            "Três vídeos MP4 offline: normal, espelhado com áudio invertido e normal com áudio invertido",
            "Os arquivos vão para a pasta Downloads/BG Download, criada automaticamente",
            "A lista de downloads mostra progresso, cancelar, excluir e compartilhar",
        ],
        "narration": (
            "O botão de downloads reúne todo o conteúdo offline: as músicas original e invertida em "
            "MP3, com metadados e capa incorporada, e três vídeos MP4 que já vêm dentro do APK, "
            "então baixá-los não exige internet. Cada arquivo baixado é salvo na pasta Downloads, "
            "dentro de BG Download, criada automaticamente no primeiro download. A lista de downloads "
            "mostra o andamento de cada arquivo, permite cancelar downloads ativos, excluir itens "
            "concluídos ou com falha, e compartilhar qualquer arquivo com outros aplicativos. Imagens "
            "abrem em tela cheia, vídeos com controles de reprodução, e áudios têm um player próprio, "
            "com pausa e barra de avanço."
        ),
    },
    {
        "id": "demo_downloads",
        "kind": "demo",
        "demo": "demo_downloads",
        "chapter": "Capítulo 7",
        "heading": "A lista de downloads, ao vivo",
        "narration": (
            "No emulador, abrimos a lista de downloads do aplicativo. É por aqui que você acompanha o "
            "que foi baixado na sessão, abre os arquivos no visualizador interno e limpa o que não "
            "precisa mais. Um único botão concentra todo o gerenciamento, sem menus escondidos."
        ),
    },
    {
        "id": "navegador",
        "kind": "text",
        "chapter": "Capítulo 8",
        "heading": "Links do criador e navegador interno",
        "lines": [
            "O menu de links reúne as páginas oficiais de Fuchsia The Jellyfish",
            "Projeto no itch.io, devlogs, perfil e redes sociais",
            "O navegador interno usa o Android WebView, com barra de endereço e pesquisa",
            "A trilha sonora continua tocando durante a navegação",
        ],
        "narration": (
            "O menu de links abre as páginas e os perfis oficiais de Fuchsia The Jellyfish: a página "
            "do projeto no itch.io, os devlogs, incluindo a publicação sobre a chegada do Bittergiggle "
            "ao PS3, o perfil do criador e as redes sociais. Ao lado, o botão do navegador abre o "
            "navegador interno, construído sobre o Android System WebView, com barra de endereço, "
            "voltar, avançar, página inicial, atualizar e acesso aos downloads. Endereços podem ser "
            "digitados, e buscas sem domínio vão para o Google. E a trilha sonora continua tocando "
            "enquanto você navega: a perda de foco não causa pausa automática."
        ),
    },
    {
        "id": "demo_links",
        "kind": "demo",
        "demo": "demo_links",
        "chapter": "Capítulo 8",
        "heading": "Links e navegador, ao vivo",
        "narration": (
            "Para encerrar a parte prática, abrimos o menu de links do criador e, em seguida, o "
            "navegador interno, digitando uma pesquisa na barra de endereço. As páginas permanecem "
            "dentro do aplicativo, e a música segue tocando ao fundo durante toda a navegação."
        ),
    },
    {
        "id": "resumo",
        "kind": "text",
        "chapter": "Capítulo 9",
        "heading": "Recapitulando o aplicativo",
        "lines": [
            "Arte e trilha embutidas no APK, sem internet",
            "Áudio e imagem invertidos, com opção de inverter só o som",
            "Velocidade de 0,5 a 2 vezes, pausa e retomada automática",
            "Salvar arte, downloads offline com capa, navegador e links do criador",
        ],
        "narration": (
            "Vamos recapitular. O Bittergiggle para Android traz a arte estática e a trilha sonora "
            "embutidas no APK, funcionando sem internet. O botão de inverter alterna entre a trilha "
            "normal e a invertida, e a imagem pode acompanhar a inversão ou não, conforme a sua "
            "preferência nas Configurações. O controle de velocidade vai de zero vírgula cinco a duas "
            "vezes, e fica salvo no aparelho. O menu da câmera salva a arte em duas versões, e o botão "
            "de downloads entrega MP3 com capa e três vídeos MP4 offline, com um gerenciador completo "
            "de progresso, cancelar, excluir e compartilhar. Por fim, o navegador interno e o menu de "
            "links mantêm você conectado ao criador original."
        ),
    },
    {
        "id": "encerramento",
        "kind": "outro",
        "chapter": "Encerramento",
        "heading": "Obrigado por assistir",
        "lines": [
            "Compatível com Android 6.0 ou mais recente, com minSdk 23",
            "O mesmo repositório também gera as versões para Windows e Linux",
            "Vídeo gerado automaticamente pelo repositório, em 1080p e 60 FPS",
            "Bittergiggle para Android | Trilha: Cipher, de Kevin MacLeod",
        ],
        "narration": (
            "E assim chegamos ao fim deste tour. O Bittergiggle para Android é compatível com o "
            "Android seis ou mais recente, e o mesmo repositório que gerou este vídeo também compila "
            "as versões para Windows e Linux. Lembre-se de visitar as páginas oficiais do criador "
            "Fuchsia The Jellyfish pelo menu de links do aplicativo. Obrigado por assistir, e até o "
            "próximo tour."
        ),
    },
]


def demo_ids() -> list[str]:
    """Unique demo ids referenced by the script, in order."""
    seen: list[str] = []
    for seg in SEGMENTS:
        demo = seg.get("demo")
        if demo and demo not in seen:
            seen.append(demo)
    return seen
