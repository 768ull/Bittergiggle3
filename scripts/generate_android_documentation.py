#!/usr/bin/env python3
"""Build a source-backed, complete documentation PDF and source/media bundle for Bittergiggle Android."""
from __future__ import annotations
import argparse, hashlib, json, os, re, subprocess, textwrap, zipfile
from datetime import datetime, timezone
from pathlib import Path
from xml.sax.saxutils import escape
from PIL import Image, ImageOps
from reportlab.lib import colors
from reportlab.lib.enums import TA_CENTER, TA_LEFT
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import getSampleStyleSheet, ParagraphStyle
from reportlab.lib.units import mm
from reportlab.platypus import SimpleDocTemplate, Paragraph, Spacer, PageBreak, Preformatted, Table, TableStyle, Image as RLImage, KeepTogether
import fitz

TEXT_EXT = {".java",".kt",".xml",".gradle",".properties",".pro",".yml",".yaml",".json",".md",".py",".sh",".toml",".txt",".html",".css",".js",".webmanifest",".cfg",".ini",".kts"}
IMG_EXT = {".png",".jpg",".jpeg",".webp",".gif",".bmp"}
MEDIA_EXT = {".mp3",".mp4",".wav",".ogg",".m4a",".aac",".flac",".webm",".mkv"}
SKIP_DIRS = {".git",".gradle","build","node_modules","__pycache__",".idea",".venv","launcher-source","bittergiggle_doc_work"}
CREATOR_LINKS = [
("Devlog original (versão AMP)","https://itch.io/devlog/946470/oh-no-the-giggle-has-claimed-thy-third-station-of-play.amp"),
("Devlog original + comentários","https://fuchsia-da-jellyfish.itch.io/bittergiggle-on-the-console/devlog/946470/oh-no-the-giggle-has-claimed-thy-third-station-of-play#comments"),
("Página oficial de downloads do criador","https://fuchsia-da-jellyfish.itch.io/bittergiggle-on-the-console#download"),
("Perfil do criador no itch.io","https://fuchsia-da-jellyfish.itch.io/"),
("Devlogs de Bittergiggle","https://fuchsia-da-jellyfish.itch.io/bittergiggle-on-the-console/devlog"),
("Bittergiggle para PSP","https://fuchsia-da-jellyfish.itch.io/bittergiggle-on-the-console/devlog/1490530/bittergiggle-for-the-playstation-portable-launch"),
("Atualização de Bittergiggle para PS Vita","https://fuchsia-da-jellyfish.itch.io/bittergiggle-on-the-console/devlog/978956/bittergiggle-for-the-playstation-vita-update"),
("Bluesky do criador","https://bsky.app/profile/owlbertwesker.bsky.social"),
("X / Twitter do criador","https://twitter.com/OwlbertWesker"),
]
TUTORIAL = [
("Início","Abertura do aplicativo, imagem principal, moldura vermelha de alinhamento e barra de controles."),
("Música","Pausar/retomar, velocidade e repetição configurável; catálogo 🎭 de efeitos de voz e estilos musicais; Para trás continua sendo a direção invertida especial."),
("Imagens","Salvar a arte atual, espelhada, original, negativa e com a moldura vermelha incorporada."),
("Downloads","Download inteligente e tradicional de PNG/M4A/MP4; ambos podem gerar o efeito de voz/estilo musical selecionado, mantendo os arquivos pré-gerados."),
("Ferramentas","Trocar imagem, submenu separado Trocar cores da moldura, retorno para Ferramentas e protetor de tela Bittergiggle DVD com geração de cores offline."),
("Navegador","Abrir páginas no navegador incorporado, endereço/pesquisa, navegação e limitações de login em iframe."),
("TV","Uso em Google TV/Android TV/Googlebook: foco, setas, OK/Enter e Voltar."),
("Config.","Preferências do aplicativo em uma área com barra de rolagem vertical, repetição automática e espelhamento sincronizado com a faixa invertida."),
("Atualizações","Conteúdo completo lido do arquivo versionado TUTORIAL-ANDROID.txt, copiado automaticamente para assets dentro de cada APK."),
]

def run(args, cwd=None):
    return subprocess.run(args, cwd=cwd, text=True, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, check=False).stdout.strip()

def sha(path):
    h=hashlib.sha256()
    with open(path,"rb") as f:
        for b in iter(lambda:f.read(1024*1024),b""): h.update(b)
    return h.hexdigest()

def files_under(root):
    result=[]
    for p in root.rglob("*"):
        if not p.is_file(): continue
        rel=p.relative_to(root)
        if any(x in SKIP_DIRS for x in rel.parts): continue
        if rel.parts and rel.parts[0] in {"dist","out","target"}: continue
        if p.name.endswith((".keystore",".jks",".p12",".pem",".key")) or p.name in {".env",".env.local"}: continue
        if p.suffix.lower() in {".apk",".idsig",".pdf",".zip"} and p.name.startswith("Bittergiggle-Android-"): continue
        result.append((rel.as_posix(),p))
    return sorted(result)

def add_page(canvas, doc):
    canvas.saveState()
    w,h=A4
    canvas.setStrokeColor(colors.HexColor("#d8dee8"))
    canvas.line(18*mm, h-15*mm, w-18*mm, h-15*mm)
    canvas.setFont("Helvetica",7)
    canvas.setFillColor(colors.HexColor("#566174"))
    canvas.drawString(18*mm, h-11.5*mm, "BITTERGIGGLE ANDROID 1.5.43  |  DOCUMENTAÇÃO TÉCNICA")
    canvas.drawRightString(w-18*mm, 10*mm, f"Página {doc.page}")
    canvas.restoreState()

def fmt_bytes(n):
    units=["B","KB","MB","GB"]
    x=float(n)
    for u in units:
        if x<1024 or u=="GB": return f"{x:.1f} {u}"
        x/=1024
    return str(n)

def safe_para(s):
    return escape(str(s)).replace("\n","<br/>")

def main():
    ap=argparse.ArgumentParser()
    ap.add_argument("--repo-root",required=True)
    ap.add_argument("--apk",required=True)
    ap.add_argument("--idsig",required=True)
    ap.add_argument("--output",required=True)
    ap.add_argument("--bundle",required=True)
    a=ap.parse_args()
    root=Path(a.repo_root).resolve()
    apk=Path(a.apk).resolve(); idsig=Path(a.idsig).resolve()
    pdf=Path(a.output).resolve(); bundle=Path(a.bundle).resolve()
    pdf.parent.mkdir(parents=True,exist_ok=True); bundle.parent.mkdir(parents=True,exist_ok=True)
    tracked=run(["git","ls-files"],cwd=root).splitlines()
    paths=files_under(root)
    by_name={name:p for name,p in paths}
    # Build the complete source/media archive, retaining binary files without conversion.
    index=[]
    with zipfile.ZipFile(bundle,"w",compression=zipfile.ZIP_DEFLATED,compresslevel=6,allowZip64=True) as z:
        for name,p in paths:
            if name in {"scripts/generate_android_documentation.py.gz"}: continue
            try:
                size=p.stat().st_size
                z.write(p,arcname="Bittergiggle3/"+name)
                index.append((name,size,sha(p)))
            except (OSError,PermissionError) as e:
                index.append((name,0,"READ ERROR: "+str(e)))
        for p in (apk,idsig):
            if not p.is_file(): raise SystemExit("Missing APK/IDSIG: "+str(p))
            z.write(p,arcname="release/"+p.name)
            index.append(("release/"+p.name,p.stat().st_size,sha(p)))
        z.writestr("DOCUMENTATION-METADATA.json",json.dumps({
            "application":"Bittergiggle Android / Googlebook",
            "version":"1.5.43","versionCode":64,"applicationId":"com.bittergiggle.android",
            "sourceCommit":run(["git","rev-parse","HEAD"],cwd=root),
            "workflowRun":os.environ.get("BITTERGIGGLE_RUN_URL",""),
            "generatedUtc":datetime.now(timezone.utc).isoformat(),
            "privateSigningMaterialIncluded":False,
            "files":len(index)
        },ensure_ascii=False,indent=2))
        z.writestr("SHA256-MANIFEST.txt","\n".join(f"{h}  {n}  ({fmt_bytes(sz)})" for n,sz,h in index))
    # Read actual build metadata and workflow tasks.
    gradle=(root/"app/build.gradle").read_text(errors="replace")
    workflow_path=root/".github/workflows/build-android.yml"
    workflow=workflow_path.read_text(errors="replace") if workflow_path.exists() else ""
    main_java=root/"app/src/main/java/com/bittergiggle/android/MainActivity.java"
    main_text=main_java.read_text(errors="replace") if main_java.exists() else ""
    app_id=re.search(r'applicationId\s+["\']([^"\']+)',gradle)
    vc=re.search(r'versionCode\s+(\d+)',gradle)
    vn=re.search(r'versionName\s+["\']([^"\']+)',gradle)
    commit=run(["git","rev-parse","HEAD"],cwd=root)
    run_url=os.environ.get("BITTERGIGGLE_RUN_URL","")
    tasks=re.findall(r'^\s*-\s*name:\s*(.+)$',workflow,re.M)
    repo_files=paths
    images=[(n,p) for n,p in repo_files if p.suffix.lower() in IMG_EXT]
    media=[(n,p) for n,p in repo_files if p.suffix.lower() in MEDIA_EXT]
    links=set(u for u in re.findall(r'https?://[^\s\"\'<>]+',"\n".join(
        p.read_text(errors="ignore") for n,p in repo_files if p.suffix.lower() in TEXT_EXT and p.stat().st_size<2_000_000)))
    links.update(u for _,u in CREATOR_LINKS)
    # Collect exact file inventory and optional media metadata.
    media_rows=[]
    for n,p in media:
        info=f"{fmt_bytes(p.stat().st_size)}"
        if p.suffix.lower() in {".mp3",".mp4",".wav",".ogg",".m4a",".aac",".flac",".webm",".mkv"}:
            probe=run(["ffprobe","-v","error","-show_entries","format=duration,format_name:stream=codec_name,width,height,sample_rate,channels","-of","json",str(p)])
            try:
                j=json.loads(probe); fmt=j.get("format",{})
                duration=fmt.get("duration")
                if duration: info+=f" | {float(duration):.2f} s"
                for st in j.get("streams",[]):
                    info+=" | "+str(st.get("codec_name",""))
                    if st.get("width"): info+=f" {st['width']}×{st['height']}"
                    if st.get("sample_rate"): info+=f" {st['sample_rate']} Hz"
                    if st.get("channels"): info+=f" {st['channels']} ch"
            except Exception: info+=" | metadados ffprobe indisponíveis"
        media_rows.append((n,info))
    styles=getSampleStyleSheet()
    styles.add(ParagraphStyle(name="CoverTitle",parent=styles["Title"],fontName="Helvetica-Bold",fontSize=28,leading=33,textColor=colors.HexColor("#173a2b"),alignment=TA_CENTER,spaceAfter=18))
    styles.add(ParagraphStyle(name="Sub",parent=styles["Normal"],fontSize=11,leading=16,alignment=TA_CENTER,textColor=colors.HexColor("#4a5968")))
    styles.add(ParagraphStyle(name="H1x",parent=styles["Heading1"],fontSize=18,leading=22,textColor=colors.HexColor("#174b34"),spaceBefore=12,spaceAfter=9))
    styles.add(ParagraphStyle(name="H2x",parent=styles["Heading2"],fontSize=12,leading=15,textColor=colors.HexColor("#24583f"),spaceBefore=8,spaceAfter=5))
    styles.add(ParagraphStyle(name="Small",parent=styles["BodyText"],fontSize=7.5,leading=10))
    styles.add(ParagraphStyle(name="CodeX",fontName="Courier",fontSize=5.3,leading=6.3,leftIndent=3,spaceAfter=2))
    styles.add(ParagraphStyle(name="Tiny",parent=styles["BodyText"],fontSize=6.5,leading=8))
    doc=SimpleDocTemplate(str(pdf),pagesize=A4,rightMargin=16*mm,leftMargin=16*mm,topMargin=21*mm,bottomMargin=17*mm,title="Bittergiggle Android 1.5.43 — documentação completa",author="Projeto Bittergiggle Android com assistência de ChatGPT",subject="Código, recursos, mídia, tutorial, workflow e pacote integral da versão nativa")
    story=[]
    story += [Spacer(1,35*mm),Paragraph("BITTERGIGGLE",styles["CoverTitle"]),Paragraph("ANDROID NATIVO  |  GOOGLEBOOK  |  VERSÃO 1.5.43",styles["Sub"]),Spacer(1,12*mm)]
    story += [Paragraph("DOCUMENTAÇÃO TÉCNICA COMPLETA",styles["CoverTitle"]),Paragraph("Código-fonte • estrutura do repositório • imagens e ícones • tutorial • áudio e vídeo • origem dos recursos • workflow de compilação • assinatura • hashes",styles["Sub"]),Spacer(1,30*mm)]
    cover_rows=[
      ["Aplicativo", "Bittergiggle for Android / Googlebook"],
      ["Package ID", app_id.group(1) if app_id else "com.bittergiggle.android"],
      ["Versão", (vn.group(1) if vn else "1.5.43")+"  |  versionCode "+(vc.group(1) if vc else "64")],
      ["Commit fonte", commit],
      ["APK", apk.name+"  |  "+fmt_bytes(apk.stat().st_size)],
      ["SHA-256 APK", sha(apk)],
      ["Gerado em UTC", datetime.now(timezone.utc).isoformat()],
    ]
    t=Table(cover_rows,colWidths=[35*mm,125*mm]);t.setStyle(TableStyle([("BACKGROUND",(0,0),(0,-1),colors.HexColor("#e8efe9")),("GRID",(0,0),(-1,-1),.3,colors.HexColor("#c9d5cc")),("FONTNAME",(0,0),(0,-1),"Helvetica-Bold"),("FONTSIZE",(0,0),(-1,-1),8),("VALIGN",(0,0),(-1,-1),"TOP"),("LEFTPADDING",(0,0),(-1,-1),6),("RIGHTPADDING",(0,0),(-1,-1),6),("TOPPADDING",(0,0),(-1,-1),6),("BOTTOMPADDING",(0,0),(-1,-1),6)]))
    story += [t,Spacer(1,12*mm),Paragraph("Este documento foi produzido a partir da árvore de arquivos e do APK gerado na execução nativa do GitHub Actions. O ZIP anexado preserva os arquivos binários originais; o PDF mostra inventários, prévias e o código textual.",styles["Small"]),PageBreak()]
    def h(title): story.append(Paragraph(escape(title),styles["H1x"]))
    def p(txt): story.append(Paragraph(safe_para(txt),styles["BodyText"]));story.append(Spacer(1,4))
    h("1. Escopo, versão e identidade do aplicativo")
    p("Este documento descreve a edição Android nativa Bittergiggle 1.5.43, construída no repositório Bittergiggle3 a partir dos recursos de distribuição para consoles preservados pelo projeto. Não é a documentação do Web App nem do contêiner PWA. O APK e o sidecar .idsig anexados são os artefatos exatos da execução que chamou este gerador.")
    p(f"Identidade: {app_id.group(1) if app_id else 'com.bittergiggle.android'}; versionName {vn.group(1) if vn else '1.5.43'}; versionCode {vc.group(1) if vc else '64'}. A árvore do projeto contém Activity Android, recursos res/, scripts de extração/geração, arquivos de workflow, mídia e os pacotes de console que alimentam a conversão.")
    h("2. Origem e método de construção")
    p("A base do projeto é o material de Bittergiggle distribuído pelo criador Fuchsia The Jellyfish em suas páginas e devlogs do itch.io, junto dos pacotes de console preservados no repositório. O trabalho de portabilidade transforma e organiza recursos destinados a diferentes plataformas para uso em uma aplicação Android própria: imagens, ícones, música, faixas invertidas e vídeos são extraídos/gerados por scripts e incorporados aos recursos Android. O código Android controla interface, mídia, controles de TV/Googlebook, navegação, permissões e exportação.")
    p("O repositório contém os pacotes originais identificados pelo workflow: Bittergiggle - BITG.wad, BittergigglePSP.zip (1), bittergiggle (1).vpk e bittergigglePS3 (1).pkg. O workflow verifica os arquivos de origem antes da preparação. Limite documentado: o extrator Android não descriptografa o conteúdo interno do PKG de PS3; por isso, este PDF não afirma que todos os dados internos desse PKG foram extraídos.")
    for label,url in CREATOR_LINKS: story.append(Paragraph(f'<link href="{escape(url)}" color="blue">{escape(label)}</link> — {escape(url)}',styles["Small"]))
    story.append(Spacer(1,6))
    h("3. Recursos funcionais documentados")
    features=[
      "Tela inicial com arte principal e moldura vermelha que acompanha a área real da imagem.",
      "Seleção entre arte original, braços abertos, close-up e close-up com fundo preto; opção de espelhamento sincronizado com a faixa invertida.",
      "Controles de áudio: pausar/retomar, alternar original/invertido, velocidade e repetição configurável nas preferências.",
      "Media Player sempre disponível com tempo decorrido, duração e barra de progresso; somente o contador “REPETE EM” e a explicação de loop ficam ocultos quando a repetição está desligada.",
      "Exportação de imagem atual, imagem espelhada e imagem com a moldura vermelha incorporada ao PNG.",
      "Download inteligente local: PNG com arte, espelhamento e moldura atuais; M4A com direção de áudio e velocidade atuais; MP4 renderizado com arte e áudio atuais.",
      "Downloads tradicionais pré-gerados de áudio original/invertido e quatro combinações de vídeo continuam disponíveis no mesmo botão.",
      "Catálogo de áudio: Normal, Para trás, 47 efeitos de voz e oito estilos musicais. Cada um dos 55 efeitos/estilos possui um arquivo AAC-LC M4A pré-renderizado e empacotado como recurso individual.",
      "As 55 faixas pré-renderizadas são transcodificadas para AAC-LC em bitrate maior e normalizadas em duas passagens para -18 LUFS / -1.5 dBTP; canal original e duração são validados. SoundTouch 2.4.1/JNI permanece no repositório.",
      "Downloads inteligentes e tradicionais exportam o efeito atual em M4A e MP4; as opções tradicionais pré-geradas continuam preservadas.",
      "Downloads de trilhas MP3 com metadados e capa; quatro combinações MP4 e personalização de arte/áudio.",
      "Navegador incorporado, histórico/endereço e suporte a abrir páginas no navegador do sistema quando um site bloqueia iframe.",
      "Interface para Android TV/Google TV/Googlebook, navegação por teclado/controle, painéis com X para fechar e tutorial guiado atualizado automaticamente pelo arquivo TUTORIAL-ANDROID.txt.",
      "Protetor de tela Bittergiggle DVD: letreiro vetorial extraído da imagem transparente enviada, preenchimento branco inicial, fundo preto, movimento contínuo com reflexão nas quatro bordas e geração procedural offline de novas cores a cada colisão com Color.HSVToColor nativo do Android, sem arquivo de paleta.",
      "Compartilhamento, manipulação de mídia e diálogos do aplicativo descritos no código-fonte."
    ]
    for x in features: story.append(Paragraph("• "+safe_para(x),styles["BodyText"]))
    h("4. Efeitos de voz e estilos musicais")
    p("O botão 🎭 reúne Normal, Para trás, 47 efeitos de voz e oito estilos musicais. Os 55 efeitos/estilos têm arquivos AAC-LC M4A individuais pré-renderizados, reproduzidos diretamente pelo MediaPlayer. Durante a importação, o workflow normaliza cada faixa em duas passagens para -18 LUFS, pico verdadeiro de -1.5 dBTP e alvo de faixa dinâmica de 11 LU, usa bitrates mais altos e verifica codec, canais e duração. Normal continua sendo a trilha principal e Para trás continua sendo a trilha invertida. SoundTouch/JNI permanece incorporado ao código para manter os componentes nativos do projeto.")
    p("Os estilos musicais são processamentos de timbre/ritmo da trilha existente, não músicas externas ou cópias de faixas do aplicativo proprietário.")
    h("5. Recurso extra — protetor de tela Bittergiggle DVD")
    p("Dentro do baú Recursos/Ferramentas há o botão 📀 BITTER GIGGLE DVD. Ele abre uma tela preta em tela cheia com somente as letras BITTER GIGGLE reconstruídas como um VectorDrawable Android branco, com contracantos transparentes. A animação move o letreiro continuamente e reflete sua direção ao tocar em qualquer borda. O letreiro começa branco; na primeira colisão e nas seguintes, o app calcula novas tonalidades com Color.HSVToColor, API nativa do Android disponível desde API 1. O gerador usa espaçamento de matiz pelo ângulo áureo e variações independentes de saturação e brilho. Não existe array de paleta, arquivo externo, biblioteca extra ou acesso à internet: os cálculos acontecem no próprio APK e funcionam completamente offline. O modo passa de 100 cores sem parar em uma lista predefinida. Limite técnico: telas RGB usam um conjunto finito de valores digitais, então a sequência pode eventualmente repetir algum valor, mas não há limite de colisões nem uma paleta fixa que se esgote. O botão de fechar e a tecla Voltar retornam ao aplicativo. A animação usa o agendamento de quadros do Android.")
    h("4. Tutorial do aplicativo — nove seções")
    for i,(name,desc) in enumerate(TUTORIAL,1):
      story.append(Paragraph(f"{i}. {escape(name)}",styles["H2x"]));p(desc)
    tutorial_source = root / "TUTORIAL-ANDROID.txt"
    if tutorial_source.is_file():
      h("5. Atualizações do tutorial empacotado no APK")
      for line in tutorial_source.read_text(encoding="utf-8").splitlines():
        if line.strip():
          p(line.strip())
    p("O arquivo TUTORIAL-ANDROID.txt é a fonte versionada do painel Atualizações dentro do aplicativo. O workflow o copia para app/src/main/assets/tutorial-android.txt a cada compilação e compara os bytes incluídos no APK antes da publicação.")
    h("6. Toolchain, workflow e tarefas executadas")
    p("Workflow: .github/workflows/build-android.yml. O build usa GitHub Actions em Ubuntu 24.04, checkout do commit, Temurin JDK 27, Gradle 9.8.2, Android SDK 36/build-tools 36.0.0, ffmpeg, p7zip e Pillow. Os arquivos e recursos de origem são verificados; os scripts preparam arte, trilha, capas, mídia e ícones; Gradle compila; apksigner valida assinaturas; o workflow calcula hashes e publica APK, .idsig, documentação e ZIP.")
    for x in tasks: story.append(Paragraph("• "+safe_para(x),styles["Small"]))
    p("A chave privada de assinatura e as senhas ficam somente nos secrets do GitHub Actions e não são incluídas no ZIP nem no PDF. O certificado público do APK é verificado pelo workflow; o fingerprint configurado no workflow pode ser consultado no próprio arquivo .github/workflows/build-android.yml.")
    h("7. Identidade criptográfica dos artefatos")
    p(f"APK SHA-256: {sha(apk)}")
    p(f"Arquivo .idsig SHA-256: {sha(idsig)}")
    p("O workflow verifica os esquemas V1, V2 e V3 incorporados no APK e produz o arquivo auxiliar V4 (.idsig). O .idsig é guardado separadamente e incluído nos anexos e no ZIP. A chave privada e sua senha foram deliberadamente excluídas.")
    h("8. Estrutura de pastas e inventário completo")
    p(f"Arquivos recolhidos para o ZIP: {len(index)}. O índice completo, tamanhos e SHA-256 estão no arquivo SHA256-MANIFEST.txt dentro do ZIP. A listagem abaixo é a árvore de arquivos desta execução.")
    for name,size,digest in index:
      story.append(Paragraph(f"{escape(name)}  |  {fmt_bytes(size)}  |  {digest[:16]}…",styles["Tiny"]))
    h("9. Imagens, quadros, arte e ícones")
    p(f"Foram encontrados {len(images)} arquivos de imagem no repositório/recursos preparados. As prévias a seguir são reduzidas para consulta; os arquivos originais, resoluções e variações completas estão no ZIP.")
    for name,path in images:
      try:
        original_size=None
        try:
          with Image.open(path) as source:
            original_size=source.size
            source.seek(0)
            im=source.copy()
          im=ImageOps.exif_transpose(im);im.load()
        except Exception:
          # Some WebP files contain a decoder edge case in Pillow; ffmpeg can
          # still extract the first displayed frame without changing the source.
          frame=pdf.parent/("first-frame-"+hashlib.sha1(name.encode()).hexdigest()[:12]+".png")
          run(["ffmpeg","-y","-hide_banner","-loglevel","error","-i",str(path),"-frames:v","1",str(frame)])
          if not frame.is_file() or frame.stat().st_size==0: raise
          with Image.open(frame) as source: im=source.copy()
        im.thumbnail((1150,950))
        tmp=pdf.parent/("preview-"+hashlib.sha1(name.encode()).hexdigest()[:12]+".png")
        im.convert("RGBA").save(tmp)
        ow,oh=original_size or im.size
        story.append(KeepTogether([Paragraph(escape(name),styles["H2x"]),RLImage(str(tmp),width=min(165*mm,im.width*.23*mm),height=min(115*mm,im.height*.23*mm),kind="proportional"),Paragraph(f"Dimensões originais: {ow} × {oh} px; {fmt_bytes(path.stat().st_size)}; SHA-256 {sha(path)}",styles["Tiny"]),Spacer(1,5)]))
      except Exception as e:
        story.append(Paragraph(f"{escape(name)} — a imagem original está preservada no ZIP; prévia não disponível: {escape(str(e))}",styles["Tiny"]))
    h("9. Áudio e vídeo")
    p(f"Arquivos de mídia identificados: {len(media)}. Áudio e vídeo completos não são convertidos em imagens; eles permanecem em formato original no ZIP anexado. O PDF registra codec, duração, dimensão, taxa de amostragem, canais e tamanho quando ffprobe consegue ler o recurso.")
    for name,info in media_rows:
      story.append(Paragraph(f"{escape(name)} — {escape(info)}",styles["Small"]))
    h("10. Links internos e externos encontrados no código")
    for url in sorted(links):
      story.append(Paragraph(f'<link href="{escape(url)}" color="blue">{escape(url)}</link>',styles["Tiny"]))
    h("11. Código-fonte integral")
    p("A secção seguinte reproduz, com numeração de linhas, todos os arquivos textuais de código, configurações, documentação, recursos XML e workflows localizados na árvore do projeto. Os arquivos binários e de mídia permanecem completos no ZIP incorporado; não são substituídos por transcrições.")
    source_files=[(n,pth) for n,pth in repo_files if pth.suffix.lower() in TEXT_EXT and pth.stat().st_size<2_500_000]
    for n,pth in source_files:
      try: content=pth.read_text(encoding="utf-8",errors="replace")
      except Exception: continue
      story.append(PageBreak());story.append(Paragraph(escape(n),styles["H2x"]))
      numbered=[]
      for no,line in enumerate(content.splitlines(),1):
        chunks=textwrap.wrap(line.expandtabs(4),width=125,replace_whitespace=False,drop_whitespace=False) or [""]
        numbered.append(f"{no:05d}  {chunks[0]}")
        numbered.extend("       "+c for c in chunks[1:])
      story.append(Preformatted("\n".join(numbered),styles["CodeX"],maxLineLength=150))
    story.append(PageBreak());h("12. Créditos, colaboração e integridade")
    p("O projeto parte dos arquivos de distribuição para consoles publicados pelo criador original e preservados pelo repositório. O trabalho de portabilidade, adaptação Android, integração dos recursos, correções do workflow e organização documental contou com assistência do ChatGPT: análise do código disponibilizado, apoio na implementação/revisão de alterações, preparação de commits e workflows e geração desta documentação. Isso não transfere a autoria original do jogo, personagens ou materiais ao ChatGPT nem substitui os créditos do criador.")
    p("Este relatório foi gerado automaticamente na execução nativa indicada na capa. Consulte o histórico de commits e o workflow vinculado para rastrear cada transformação. A listagem do ZIP e os hashes permitem verificar os bytes dos arquivos arquivados.")
    doc.build(story,onFirstPage=add_page,onLaterPages=add_page)
    # Attach the complete media/source archive and exact APK outputs inside the PDF as well.
    d=fitz.open(pdf)
    for name,path,desc in [
      (bundle.name,bundle,"Arquivo integral de código-fonte, pastas, mídia e pacotes originais"),
      (apk.name,apk,"APK Android nativo exato desta execução"),
      (idsig.name,idsig,"Sidecar de assinatura V4 correspondente ao APK")
    ]:
      d.embfile_add(name,Path(path).read_bytes(),desc=desc)
    d.set_metadata({"title":"Bittergiggle Android 1.5.43 — documentação completa","author":"Projeto Bittergiggle Android com assistência de ChatGPT","subject":"Código-fonte, mídias, tutorial, workflow e pacote integral"})
    d.saveIncr(); d.close()
    check=fitz.open(pdf)
    pages=len(check); attachments=check.embfile_names(); check.close()
    if pages<12 or bundle.name not in attachments or apk.name not in attachments or idsig.name not in attachments:
      raise SystemExit(f"PDF validation failed: {pages} pages; attachments={attachments}")
    print(f"PDF_OK pages={pages} bytes={pdf.stat().st_size}; ZIP_OK bytes={bundle.stat().st_size}; source_files={len(source_files)}; images={len(images)}; media={len(media)}; attachments=3")
    return 0

if __name__=="__main__": raise SystemExit(main())
