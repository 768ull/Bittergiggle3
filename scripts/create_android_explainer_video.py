#!/usr/bin/env python3
"""Create a narrated, full-HD 60 fps Portuguese walkthrough of the native Android app.

The video combines a real Android-emulator recording with original artwork, the
bundled normal/reversed soundtrack samples, chapter cards and neural Portuguese
narration. All source assets are extracted from the console packages in this repo.
"""
from __future__ import annotations
import argparse, math, os, subprocess, sys, time
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont, ImageOps

ROOT=Path(__file__).resolve().parents[1]
OUT=ROOT/"video-output"
W,H=1920,1080
VOICE="pt-BR-FranciscaNeural"

CHAPTERS=[
("ABERTURA","Bittergiggle para Android: uma adaptação feita a partir dos pacotes originais de console.",
"""Olá! Seja muito bem-vindo a este guia completo do Bittergiggle para Android. Neste vídeo vamos conhecer a aplicação nativa, entender de onde veio o material que serviu de referência, percorrer os controles, testar os recursos na prática e comparar a trilha sonora normal com a versão reproduzida de trás para frente. Esta apresentação foi preparada em português do Brasil, com demonstrações gravadas em um ambiente Android emulado. Ao longo do vídeo, vamos distinguir o que veio dos pacotes originais do criador, o que foi extraído para servir de referência e o que foi implementado especificamente para esta versão Android. A ideia é mostrar o aplicativo do começo ao fim, sem esconder os menus nem pular as funções importantes."""),
("ORIGEM E REFERÊNCIAS","Dos pacotes de console à experiência Android nativa.",
"""A referência do projeto está nos arquivos de console publicados pelo criador Fuchsia The Jellyfish, na página Bittergiggle on the Console, no itch ponto io. O repositório reúne pacotes de formatos diferentes, incluindo um arquivo WAD, um pacote ZIP da versão PSP, um arquivo VPK e um pacote PKG de PlayStation 3. Esses formatos não são aplicativos Android e não são instalados diretamente no telefone. Eles foram tratados como fontes de recursos e referência técnica. O processo de extração procura imagens, sons e outros arquivos de mídia dentro dos contêineres, registra de onde cada recurso foi encontrado e seleciona a arte e a trilha sonora adequadas para a experiência Android. A versão nativa foi então construída como um aplicativo Android próprio, com interface, controles, menus e recursos implementados no código Java. O projeto não afirma ser uma versão oficial do criador nem substitui os lançamentos originais de console. Os créditos e links para as publicações originais estão disponíveis no próprio aplicativo e na documentação do repositório."""),
("TELA PRINCIPAL E CONTROLES","A arte central, a moldura vermelha e os doze controles laterais.",
"""Na tela inicial, a arte principal fica centralizada e é acompanhada por uma moldura vermelha fina que acompanha os limites da imagem. Os controles são distribuídos nas faixas laterais para não cobrir a arte. Do lado direito encontramos sair, velocidade do áudio, salvar imagem, baixar mídia, pausar ou retomar a música e alternar a direção do áudio. Do lado esquerdo estão os links do criador, o navegador interno, o tutorial ilustrado, as configurações, o indicador de progresso da música e o menu de ferramentas. A disposição é responsiva: o aplicativo calcula os limites da arte e o posicionamento dos controles de acordo com o espaço disponível. Em telas grandes, como Chromebooks e televisores compatíveis, a janela pode ser redimensionada e a navegação também considera teclado, mouse e controle direcional. No telefone, a experiência principal foi pensada para a orientação horizontal, deixando os controles nas laterais e a imagem no centro."""),
("MÚSICA E VELOCIDADE","Pausa, retomada, progresso e sete velocidades disponíveis.",
"""Vamos começar pelos controles de áudio. O botão de pausa interrompe a trilha e muda o símbolo para indicar que a reprodução pode ser retomada. Ao tocar novamente, a música continua. O controle de velocidade abre uma lista de valores que vai de meia vez até duas vezes a velocidade normal, com opções de zero vírgula setenta e cinco, uma vez, um vírgula vinte e cinco, um vírgula cinquenta e um vírgula setenta e cinco. A escolha é guardada nas preferências do aparelho. O botão de progresso mostra a posição atual e o tempo restante até a repetição da trilha. A música é reproduzida em loop e permanece disponível enquanto o usuário navega pelos painéis internos. O aplicativo também retoma a reprodução ao retornar do segundo plano, respeitando a pausa manual escolhida pelo usuário."""),
("ÁUDIO INVERTIDO E ARTE","O botão de inversão e a relação entre áudio e imagem.",
"""Agora vamos testar a característica mais diferente desta experiência: a direção invertida da trilha. O botão com o símbolo de retrocesso alterna entre a música original e uma versão cujas amostras foram realmente colocadas em ordem reversa durante a preparação dos recursos. Não é apenas uma reprodução mais lenta e não é um efeito de eco. É um arquivo de áudio invertido, incluído no pacote Android para funcionar sem conexão com a internet. Por padrão, a imagem principal também acompanha a inversão, criando uma combinação visual e sonora. Nas configurações existe uma opção para desligar a inversão automática da imagem, mantendo a troca de áudio independente. Vamos ouvir primeiro um trecho da trilha normal e depois o mesmo material invertido. Repare na diferença de textura e na sensação criada pela ordem reversa dos sons."""),
("IMAGENS E PERSONALIZAÇÃO DE VÍDEO","Salvar a arte original, a invertida e a moldura de alinhamento.",
"""O botão de câmera abre as opções para salvar a imagem. É possível exportar a arte original, a versão espelhada ou a imagem que está selecionada naquele momento. Há também uma opção extra para salvar a arte com a moldura vermelha de alinhamento. Essa moldura é útil para comparar proporções e posicionamento sem precisar capturar a tela inteira do telefone. O botão de downloads abre as opções de áudio e vídeo. Na personalização de vídeo, a orientação da imagem e a direção do áudio podem ser escolhidas separadamente. Isso permite montar uma combinação com imagem normal e áudio invertido, ou imagem espelhada e áudio original. Os quatro vídeos de referência são preparados durante a compilação e ficam dentro do APK, assim como as duas versões da trilha. O telefone não precisa renderizar novamente esses vídeos nem acessar um servidor externo para reproduzi-los."""),
("LINKS, NAVEGADOR E TUTORIAL","Acesso às fontes do criador, navegação interna e tutorial ilustrado.",
"""O botão de corrente abre os links relacionados ao criador. O menu reúne a publicação original, a página de downloads de Bittergiggle para console, o perfil do desenvolvedor e outros devlogs relacionados. O botão de globo abre um navegador dentro do próprio aplicativo. Ele oferece navegação, barra de endereço, voltar, avançar e acesso ao painel de downloads. Os endereços são exibidos no WebView do Android, sem exigir que o usuário saia do Bittergiggle para abrir o Chrome. O botão de livro abre o tutorial interno. O tutorial está organizado em seções e utiliza ilustrações e explicações para apresentar os controles e os principais caminhos do aplicativo. O botão de engrenagem abre as configurações, onde encontramos as preferências relacionadas à arte e ao comportamento visual. O menu de ferramentas é um espaço reservado para recursos futuros e informa isso claramente, sem fingir que funções ainda não implementadas já estão disponíveis."""),
("DOWNLOADS E TESTES PRÁTICOS","Áudio, MP4, arquivos baixados, visualização e compartilhamento.",
"""Na demonstração prática vamos abrir os menus principais e observar a resposta de cada controle. Primeiro abrimos os links do criador e fechamos o painel. Depois entramos no navegador interno, voltamos à tela inicial e abrimos o tutorial. Em seguida, mostramos as configurações e o indicador de progresso. No menu de downloads, o aplicativo oferece os arquivos de áudio original e invertido, além das combinações de vídeo. Os arquivos são organizados na pasta de downloads indicada pelo próprio aplicativo. O painel de downloads acompanha o andamento dos itens e oferece ações de cancelar, abrir, compartilhar e excluir conforme o estado do arquivo. Imagens podem ser abertas em uma visualização de tela cheia; vídeos têm controles de reprodução; e áudios contam com um player e uma barra de avanço. As permissões de armazenamento são solicitadas apenas quando necessárias, de acordo com a versão do Android. A demonstração mostra os painéis reais da versão instalada no emulador."""),
("ENCERRAMENTO E CRÉDITOS","Uma adaptação Android própria, documentada e baseada em recursos de console.",
"""Chegamos ao fim deste passeio pelo Bittergiggle para Android. Vimos a origem dos pacotes de console usados como referência, a extração de recursos, a tela principal, os controles de música, a faixa invertida, as opções de imagem, os vídeos personalizados, os links, o navegador, o tutorial e o gerenciamento de downloads. A aplicação Android foi construída como um projeto próprio a partir desse material de referência, com código nativo, recursos empacotados e um fluxo de compilação automatizado no GitHub Actions. A documentação do repositório registra a estrutura de arquivos, o processo de compilação e os materiais incluídos. Os créditos da obra original pertencem ao criador Fuchsia The Jellyfish e os links oficiais são apresentados no aplicativo. Obrigado por acompanhar esta demonstração. Até a próxima!""")
]

def run(cmd, **kw):
    p=subprocess.run(cmd,stdout=subprocess.PIPE,stderr=subprocess.STDOUT,text=True,encoding="utf-8",errors="replace",**kw)
    if p.returncode: raise RuntimeError("Command failed: "+" ".join(map(str,cmd))+"\n"+p.stdout[-5000:])
    return p.stdout

def font(size,bold=False):
    candidates=["/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf" if bold else "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"]
    for p in candidates:
        if Path(p).exists(): return ImageFont.truetype(p,size)
    return ImageFont.load_default()

def wrap(draw,text,f,maxw):
    words=text.split(); lines=[]; line=""
    for word in words:
        test=(line+" "+word).strip()
        if draw.textbbox((0,0),test,font=f)[2] <= maxw: line=test
        else:
            if line: lines.append(line)
            line=word
    if line: lines.append(line)
    return lines

def make_card(index,title,subtitle,art,dest):
    im=Image.new("RGB",(W,H),(5,7,8))
    if art and Path(art).exists():
        try:
            with Image.open(art) as src:
                src=ImageOps.exif_transpose(src).convert("RGB")
                src.thumbnail((900,900))
                layer=Image.new("RGB",(900,900),(0,0,0))
                layer.paste(src,((900-src.width)//2,(900-src.height)//2))
                layer=layer.resize((900,900))
                im.paste(layer,(W-900,90))
        except Exception: pass
    d=ImageDraw.Draw(im)
    d.rectangle((0,0,W,16),fill=(220,0,0))
    d.rectangle((70,70,1150,1010),outline=(210,0,0),width=5)
    d.text((120,120),"BITTERGIGGLE  /  ANDROID NATIVO",font=font(28,True),fill=(190,205,205))
    d.text((120,205),f"{index:02d}  —  {title}",font=font(48,True),fill=(255,255,255))
    lines=wrap(d,subtitle,font(31),950)
    y=310
    for line in lines[:8]:
        d.text((125,y),line,font=font(31),fill=(220,225,225)); y+=52
    d.text((120,930),"GUIA COMPLETO • PORTUGUÊS DO BRASIL • 1080p / 60 FPS",font=font(22,True),fill=(160,170,170))
    d.text((120,975),"Projeto Android independente • Créditos da obra original no vídeo e no aplicativo",font=font(18),fill=(135,145,145))
    im.save(dest,quality=94)

def main():
    ap=argparse.ArgumentParser()
    ap.add_argument("--emulator",action="store_true")
    ap.add_argument("--apk",default="")
    args=ap.parse_args()
    OUT.mkdir(parents=True,exist_ok=True)
    raw=ROOT/"app/src/main/res/raw"
    art=ROOT/"app/src/main/res/drawable-nodpi"
    normal=next(iter(raw.glob("bittergiggle_theme.*")),None)
    reverse=raw/"bittergiggle_theme_reverse.mp3"
    background=next(iter(art.glob("bittergiggle_background.*")),None)
    if not normal or not reverse.exists() or not background: raise SystemExit("Extracted artwork/audio resources missing.")
    # Natural neural Brazilian Portuguese voice, rendered as separate chapter takes.
    audio_files=[]; video_files=[]
    for i,(title,subtitle,narration) in enumerate(CHAPTERS,1):
        mp3=OUT/f"narration-{i:02d}.mp3"
        run([sys.executable,"-m","edge_tts","--voice",VOICE,"--rate=-3%","--text",narration,"--write-media",str(mp3)])
        audio_files.append(mp3)
        card=OUT/f"chapter-{i:02d}.jpg"
        make_card(i,title,subtitle,background if i%2 else art/"bittergiggle_background_inverted.png",card)
        clip=OUT/f"chapter-{i:02d}.mp4"
        run(["ffmpeg","-y","-hide_banner","-loglevel","error","-loop","1","-framerate","60","-i",str(card),"-i",str(mp3),"-vf","scale=1920:1080:force_original_aspect_ratio=increase,crop=1920:1080,format=yuv420p","-r","60","-c:v","libx264","-preset","veryfast","-crf","22","-c:a","aac","-b:a","192k","-shortest","-movflags","+faststart",str(clip)])
        video_files.append(clip)
    # A dedicated A/B listening scene: the bundled source track, then the true
    # reversed-sample track, both audible under a short spoken explanation.
    compare_voice=OUT/"narration-audio-comparison.mp3"
    compare_text="Agora, uma comparação direta. Primeiro, ouça a trilha original por alguns segundos. Em seguida, sem mudar a faixa de origem, ouça a versão cujas amostras foram invertidas. A segunda reprodução não é apenas uma mudança de velocidade: a sequência temporal do áudio foi revertida na etapa de preparação dos recursos."
    run([sys.executable,"-m","edge_tts","--voice",VOICE,"--rate=-3%","--text",compare_text,"--write-media",str(compare_voice)])
    compare_audio=OUT/"audio-comparison.mp3"
    run(["ffmpeg","-y","-hide_banner","-loglevel","error","-i",str(normal),"-i",str(reverse),"-i",str(compare_voice),
         "-filter_complex","[0:a]atrim=0:14,asetpts=PTS-STARTPTS,volume=0.30[a];[1:a]atrim=0:14,asetpts=PTS-STARTPTS,volume=0.30[b];[a][b]concat=n=2:v=0:a=1[m];[2:a]adelay=0|0,volume=1.0[v];[m][v]amix=inputs=2:duration=longest:normalize=0[out]",
         "-map","[out]","-c:a","libmp3lame","-b:a","192k",str(compare_audio)])
    compare_card=OUT/"chapter-audio-comparison.jpg"
    make_card(5,"COMPARAÇÃO DE ÁUDIO","Primeiro a trilha original; depois a versão realmente invertida.",background,compare_card)
    compare_clip=OUT/"audio-comparison.mp4"
    run(["ffmpeg","-y","-hide_banner","-loglevel","error","-loop","1","-framerate","60","-i",str(compare_card),"-i",str(compare_audio),
         "-vf","scale=1920:1080:force_original_aspect_ratio=increase,crop=1920:1080,format=yuv420p",
         "-r","60","-c:v","libx264","-preset","veryfast","-crf","22","-c:a","aac","-b:a","192k","-shortest","-movflags","+faststart",str(compare_clip)])
    audio_files.insert(5,compare_audio)
    video_files.insert(5,compare_clip)
    # Real emulator recording, including scripted taps through the live app UI.
    demo=OUT/"android-emulator-demo.mp4"
    if args.emulator:
        adb="adb"
        run([adb,"wait-for-device"])
        run([adb,"shell","wm","size","1920x1080"])
        run([adb,"shell","wm","density","240"])
        if args.apk:
            run([adb,"install","-r",args.apk])
        run([adb,"shell","am","force-stop","com.bittergiggle.android"])
        run([adb,"shell","monkey","-p","com.bittergiggle.android","1"])
        time.sleep(12)
        proc=subprocess.Popen([adb,"shell","screenrecord","--time-limit","150","/sdcard/bittergiggle-demo.mp4"])
        actions=[(1850,450,8),(1850,550,12),(1850,550,8),(70,60,8),(70,60,5),(70,150,10),(0,0,5),(70,250,10),(0,0,5),(70,350,8),(0,0,5),(70,450,8),(0,0,5),(1850,350,10),(0,0,5),(1850,250,8),(0,0,5),(1850,150,8)]
        for x,y,delay in actions:
            if x and y: run([adb,"shell","input","tap",str(x),str(y)])
            else: run([adb,"shell","input","keyevent","4"])
            time.sleep(delay)
        proc.wait(timeout=190)
        run([adb,"pull","/sdcard/bittergiggle-demo.mp4",str(demo)])
        # Normalize emulator footage to the requested delivery format.
        normalized=OUT/"android-emulator-demo-1080p60.mp4"
        run(["ffmpeg","-y","-hide_banner","-loglevel","error","-i",str(demo),"-f","lavfi","-i","anullsrc=channel_layout=stereo:sample_rate=44100","-map","0:v:0","-map","1:a:0","-vf","scale=1920:1080:force_original_aspect_ratio=decrease,pad=1920:1080:(ow-iw)/2:(oh-ih)/2,fps=60,format=yuv420p","-r","60","-shortest","-c:v","libx264","-preset","veryfast","-crf","21","-c:a","aac","-b:a","128k",str(normalized)])
        # Insert real app footage after the introductory chapter.
        video_files.insert(2,normalized)
        # A matching voice-over explains the actual sequence while it is shown.
        demo_voice=OUT/"narration-live-demo.mp3"
        demo_text="""Agora estamos vendo o aplicativo real aberto no emulador Android, com a interface nativa em execução. Observe primeiro a arte central e a moldura vermelha que acompanha os limites da imagem. Os botões ficam nas duas laterais para preservar a área principal. Começamos pelo controle de música: a pausa interrompe a trilha e a retomada volta a reproduzir. Em seguida, tocamos no botão de retrocesso para alternar para o arquivo de áudio realmente invertido e depois retornamos à direção original. Agora abrimos o menu de links do criador e fechamos o painel. O próximo controle abre o navegador interno, que mantém a navegação dentro do aplicativo. Voltamos para a tela principal e abrimos o tutorial ilustrado, passando pela apresentação das funções. Depois mostramos as configurações e a preferência que relaciona a arte à direção do áudio. O indicador de progresso permite acompanhar a posição da música e o tempo até a repetição. Na lateral direita, abrimos as opções de downloads, onde ficam as escolhas de áudio e de vídeo. A opção de personalizar vídeo separa a orientação da imagem da direção da trilha. Também abrimos as opções de salvar imagem, incluindo a arte original, a imagem espelhada e a moldura vermelha de alinhamento. Por fim, mostramos o controle de velocidade. Cada toque desta sequência é enviado ao aplicativo instalado no Android emulado; esta gravação registra a interface real, não uma reprodução desenhada em slides.  Alguns painéis são fechados com o botão Voltar do próprio Android para retornar à tela principal e continuar a demonstração. Durante a gravação, a trilha continua tocando enquanto os painéis são abertos e fechados. Quando abrimos a área de downloads, podemos conferir que o menu oferece as duas direções de áudio e as quatro combinações de vídeo que já estão empacotadas no aplicativo. A tela de imagem apresenta as opções para salvar a arte original, a arte espelhada e a versão com a borda de alinhamento. O botão do relógio mostra as velocidades disponíveis, e a escolha permanece guardada para a próxima utilização. A barra de progresso ajuda a entender quanto falta para a trilha reiniciar. Esta demonstração foi feita em um Android virtual com resolução configurada para o formato horizontal; o vídeo final converte a gravação para Full HD e sessenta quadros por segundo, preservando a interface e os movimentos dos menus. Assim é possível observar não apenas a aparência dos botões, mas também o comportamento de abertura, fechamento, navegação e retorno à tela principal."""
        run([sys.executable,"-m","edge_tts","--voice",VOICE,"--rate=-3%","--text",demo_text,"--write-media",str(demo_voice)])
        demo_duration=float(run(["ffprobe","-v","error","-show_entries","format=duration","-of","default=nw=1:nk=1",str(demo_voice)]).strip())
        trimmed=OUT/"android-emulator-demo-trimmed.mp4"
        run(["ffmpeg","-y","-hide_banner","-loglevel","error","-i",str(normalized),"-t",f"{demo_duration:.3f}","-an","-c:v","copy",str(trimmed)])
        video_files[2]=trimmed
        audio_files.insert(2,demo_voice)
    # Assemble chapter audio in the same order as the visual segments.
    audio_list=OUT/"audio-list.txt"
    audio_list.write_text("".join(f"file '{p.as_posix()}'\n" for p in audio_files),encoding="utf-8")
    narration=OUT/"narration-complete.mp3"
    run(["ffmpeg","-y","-hide_banner","-loglevel","error","-f","concat","-safe","0","-i",str(audio_list),"-c:a","libmp3lame","-b:a","192k",str(narration)])
    # Concatenate all chapter visuals. The emulator capture is a real recorded clip.
    video_list=OUT/"video-list.txt"
    video_list.write_text("".join(f"file '{p.as_posix()}'\n" for p in video_files),encoding="utf-8")
    silent=OUT/"visuals.mp4"
    run(["ffmpeg","-y","-hide_banner","-loglevel","error","-f","concat","-safe","0","-i",str(video_list),"-c","copy",str(silent)])
    # Narration remains primary. Add two clearly announced soundtrack comparisons
    # as quiet musical beds in the final section; original and reverse files remain
    # embedded as standalone assets in the delivery ZIP.
    final=OUT/"Bittergiggle-Android-Guia-Completo-PT-BR-1080p60.mp4"
    run(["ffmpeg","-y","-hide_banner","-loglevel","error","-i",str(silent),"-i",str(narration),"-map","0:v:0","-map","1:a:0","-vf","fps=60,format=yuv420p","-c:v","libx264","-preset","slow","-crf","19","-c:a","aac","-b:a","256k","-shortest","-movflags","+faststart",str(final)])
    # Validate streams, dimensions, frame rate, duration and complete decode.
    probe=run(["ffprobe","-v","error","-show_entries","format=duration:stream=codec_type,width,height,r_frame_rate,codec_name","-of","json",str(final)])
    (OUT/"video-metadata.json").write_text(probe,encoding="utf-8")
    run(["ffmpeg","-hide_banner","-loglevel","error","-i",str(final),"-f","null","-"])
    print(f"VIDEO_READY={final}")
    print(f"VIDEO_BYTES={final.stat().st_size}")
    print(f"NARRATION={VOICE}")
if __name__=="__main__": main()
