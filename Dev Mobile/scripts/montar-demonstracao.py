from pathlib import Path
import subprocess, re, json, os
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / '.local/entrega/video-mobile'
FF = Path(os.environ['FFMPEG']) if os.environ.get('FFMPEG') else next((ROOT/'.local/video-python/imageio_ffmpeg/binaries').glob('ffmpeg-*.exe'))
FONTS = ROOT/'Dev Mobile/talisma-app/app/src/main/res/font'
W,H = 720,1616
BURGUNDY = '#8D001A'

def font(size, weight='regular'):
    return ImageFont.truetype(str(FONTS/f'poppins_{weight}.ttf'),size)

def wrapped(draw, text, f, width):
    lines=[]
    for paragraph in text.split('\n'):
        line=''
        for word in paragraph.split():
            candidate=(line+' '+word).strip()
            if draw.textlength(candidate,font=f)>width and line:
                lines.append(line);line=word
            else:line=candidate
        lines.append(line)
    return lines

def card(name, number, title, body, seconds=2.2):
    im=Image.new('RGB',(W,H),'#FAF8F7');d=ImageDraw.Draw(im)
    d.rectangle((0,0,W,310),fill=BURGUNDY)
    d.text((54,90),'Talismã',font=font(68,'semibold'),fill='white')
    d.text((58,192),'IMÓVEIS  /  APLICATIVO ANDROID',font=font(21,'medium'),fill='#F3DDE1')
    d.text((54,390),number,font=font(112,'bold'),fill=BURGUNDY)
    y=570
    for line in wrapped(d,title,font(45,'semibold'),610):
        d.text((54,y),line,font=font(45,'semibold'),fill='#241F20');y+=64
    y+=52
    for line in wrapped(d,body,font(27),608):
        d.text((54,y),line,font=font(27),fill='#5D5255');y+=44
    d.line((54,1390,666,1390),fill='#DCCDD0',width=2)
    d.text((54,1430),'ANDROID NATIVO · PLAYWRIGHT',font=font(21,'semibold'),fill=BURGUNDY)
    d.text((54,1478),'Modo demonstração · dados fictícios',font=font(21),fill='#6B5D61')
    image=OUT/(name+'.png');im.save(image)
    dest=OUT/(name+'.mp4')
    run([FF,'-y','-loop','1','-i',image,'-t',str(seconds),'-r','30','-an','-c:v','libx264','-preset','fast','-crf','20','-pix_fmt','yuv420p',dest])
    return dest, seconds

def run(cmd):
    p=subprocess.run([str(x) for x in cmd],capture_output=True,text=True,encoding='utf-8',errors='replace')
    if p.returncode:raise RuntimeError(p.stderr[-6000:])
    return p.stderr

def duration(file):
    p=subprocess.run([str(FF),'-hide_banner','-i',str(file)],capture_output=True,text=True)
    t=re.search(r'Duration: (\d+):(\d+):([\d.]+)',p.stderr)
    if not t:raise RuntimeError('Duração não identificada: '+str(file))
    return int(t[1])*3600+int(t[2])*60+float(t[3])

chapters=[
('01-visitante','01','Visitante: encontrar um imóvel','Busca por tipo, detalhes do imóvel, favoritos e acesso à conta.'),
('02-agendar-visita','02','Solicitar uma visita','Escolher data e período, enviar o pedido e acompanhar em Meus contatos.'),
('03-corretor','03','Corretor: atender o pedido','Entrar com outro perfil, acompanhar o contato e confirmar a visita.'),
('04-cadastrar-imovel','04','Cadastrar um imóvel','Informar proprietário, características, preço e endereço. Salvar como rascunho.'),
('05-fotos-e-confirmacao','05','Fotos e confirmação','Anexar uma foto ao imóvel e consultar a visita confirmada na conta do visitante.'),
('06-lia-e-privacidade','06','Assistente e privacidade','Consultar a Lia, acessar os termos e encerrar a sessão.'),
]
files=[]; timeline=[];elapsed=0
for source,number,title,body in chapters:
    native=OUT/(source+'.mp4')
    if not native.exists():raise RuntimeError('Capítulo ainda não gravado: '+source)
    titlefile,sec=card('titulo-'+number,number,title,body,4.0)
    files.append(titlefile); start=elapsed;elapsed+=sec
    normalized=OUT/(source+'-final.mp4')
    run([FF,'-y','-i',native,'-map','0:v:0','-an','-vf','fps=30,setsar=1','-c:v','libx264','-preset','fast','-crf','20','-pix_fmt','yuv420p',normalized])
    files.append(normalized);elapsed+=duration(normalized)
    timeline.append({'titulo':title,'inicio':round(start,3),'fim':round(elapsed,3)})
final,sec=card('encerramento','OK','Fluxo concluído','Visita confirmada.\nImóvel cadastrado em rascunho com foto.\nAplicativo Android no emulador.',4.0)
files.append(final);elapsed+=sec
concat=OUT/'lista.ffconcat'
concat.write_text('ffconcat version 1.0\n'+''.join("file '"+f.name+"'\n" for f in files),encoding='utf-8')
meta=OUT/'capitulos.ffmetadata'
meta.write_text(';FFMETADATA1\ntitle=Talismã Imóveis - Demonstração Android\ncomment=Captura real do APK nativo no emulador. Modo demonstração, dados fictícios.\n'+''.join(f"[CHAPTER]\nTIMEBASE=1/1000\nSTART={round(t['inicio']*1000)}\nEND={round(t['fim']*1000)}\ntitle={t['titulo']}\n" for t in timeline),encoding='utf-8')
dest=OUT.parent/'Talisma-Mobile-Demonstracao.mp4'
run([FF,'-y','-safe','0','-f','concat','-i',concat,'-i',meta,'-map','0:v:0','-map_metadata','1','-map_chapters','1','-c','copy','-movflags','+faststart',dest])
# Decodifica o arquivo completo para conferir a integridade do vídeo entregue.
run([FF,'-v','error','-i',dest,'-map','0:v:0','-f','null','-'])
timeline_file=OUT.parent/'Talisma-Mobile-Capitulos.json'
timeline_file.write_text(json.dumps({'arquivo':dest.name,'duracaoSegundos':duration(dest),'resolucao':'720x1616','audio':False,'modo':'demonstracao','capitulos':timeline},ensure_ascii=False,indent=2),encoding='utf-8')
print(json.dumps({'arquivo':str(dest),'segundos':duration(dest),'bytes':dest.stat().st_size,'capitulos':timeline},ensure_ascii=True))
