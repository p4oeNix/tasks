from icons import *
from icons import mark,sc,seg
import sheet
ID=(1,0,0,1,0,0)
def brackets(i,c,w=5.6,x=26,t=36,b=72,l=7):
    for m in (None,MIR): i.p(f'M{x+l} {t} L{x} {t} L{x} {b} L{x+l} {b}',None,c,w,m=m)
def scale(i,s,cy=54):
    i.items=[(xf(d,(s,0,0,s,54-54*s,cy-cy*s)),f,st,w*s) for d,f,st,w in i.items]; return i
def dynamite(F,B):
    i=I(B)
    i.p('M38 28 C34 16 48 15 50 27',None,F,3); i.p('M58 28 C60 15 74 16 70 28',None,F,3)
    for x in (24.5,45.7,67): i.p(R(x,24,16.5,60,4),F)
    i.p(R(17.5,30.5,73,47,7),B); i.p(R(21,34,66,40,5),F)
    mark(i,sc(.68,54,48.5),B,F)
    for ch,x in(('0',41),('0',48),('0',56.2),('4',63.2)): seg(i,x,64,4.2,5.6,ch,B,1.7)
    i.p(E(54.2,65.4,.95),B); i.p(E(54.2,68.4,.95),B)
    return scale(i,.86)
def fuse(F,B):
    i=I(B); brackets(i,F)
    i.p('M36.5 47 L36.5 70',None,F,6.4); i.p('M50 43 C52 36 57 34 60 37.5',None,F,3)
    i.p(xf(R(45.5,40,8,5,1),rot(25,49.5,42.5)),F); i.p(E(44.5,53,11),F)
    i.p('M41.6 48.4 L50 53.2 L41.6 58 Z',B); i.p(star(61,37.5,8,6.8,3),F)
    i.p('M71 47 L62.5 59.5 L62.5 61 L74.5 61 M71 47 L71 69',None,F,5.4)
    return scale(i,.94)
def bomb(F,B):
    i=I(B)
    i.p('M66 36 C70 27 76 26 79 31',None,F,3.2); i.p(star(79,33,8,8.5,3.9),F)
    i.p(xf(R(56,33,14,9,2),rot(30,63,38)),F); i.p(E(51,60,24),F)
    i.p('M34 55 C36 48 40 44 45 42',None,B,3)
    for m in (ID,(-1,0,0,1,104,0)): i.p('M38.5 54.5 L49 59.5 C49 65 39.5 66 38.5 54.5 Z',B,m=m)
    i.p('M40 70 C46 78 58 78 64 70 C58 72.5 46 72.5 40 70 Z',B)
    return i
def skull(F,B):
    i=I(B)
    i.p('M29 58 C26 34 38 24 54 24 C70 24 82 34 79 58',None,F,4.6)
    i.p('M35 54 C35 40 43 33 54 33 C65 33 73 40 73 54 C73 61 71 65 67 68 L67 79 C67 82 65 83 62 83 L46 83 C43 83 41 82 41 79 L41 68 C37 65 35 61 35 54 Z',F)
    for m in (None,MIR):
        i.p('M39.5 54 C41 50 47 51 50 55 C51 60 48 64 43.5 64 C39 64 38 58 39.5 54 Z',B,m=m); i.p(R(23,48,9.5,22,4.5),F,m=m)
    i.p('M54 63 L50.5 70 L57.5 70 Z',B)
    for x in (47.5,54,60.5): i.p(f'M{x} 75.5 L{x} 84',None,B,2.2)
    i.p('M60 32 L57.5 38 L61.5 41 L59 46',None,B,1.9)
    return i
def cat(F,B):
    i=I(B)
    i.p('M28 60 C26 35 38 25 54 25 C70 25 82 35 80 60',None,F,3.6)
    i.p('M36 58 L35 36 L46 44 C51 42.5 57 42.5 62 44 L73 36 L72 58 C74 73 65 80 54 80 C43 80 34 73 36 58 Z',F)
    i.p('M38.5 55 L51 57.6 C50.5 65.5 41 67 38.5 55 Z',B); i.p('M45.5 57 L45.5 61.6',None,F,2.2)
    i.p('M58 59 C61 62.5 66.5 62.5 69.5 59',None,B,2.6)
    i.p('M51.6 66 L56.4 66 L54 69 Z',B); i.p('M47.5 74.5 C50 71.4 58 71.4 60.5 74.5',None,B,2.2); i.p('M57 72.6 L60.8 73.6 L58 77.4 Z',B)
    for m in (None,MIR): i.p(R(22.5,51,10,20,5),F,m=m)
    return i
def phoenix(F,B):
    i=I(B)
    w='M55 70 C40 70 26 60 22 38 C27 44 32 47 36 47 C30 41 28 33 30 24 C34 33 40 39 45 42 C42 37 42 31 44 26 C46 36 51 43 55 48 Z'
    for m in (None,MIR): i.p(w,F,m=m)
    i.p('M54 62 C46 70 42 76 43 84 C46 81 48 80 49 80 C49 86 51 90 54 94 C57 90 59 86 59 80 C60 80 62 81 65 84 C66 76 62 70 54 62 Z',F)
    i.p('M54 24 C52 28 50 30 50 34 C45 38 46 44 48 48 C46 56 47 64 54 70 C61 64 62 56 60 48 C62 44 63 38 58 34 C58 30 56 28 54 24 Z',F,B,2)
    i.p('M50.5 41.5 L54 50.5 L57.5 41.5 Z',B)
    for m in (None,MIR): i.p('M48.2 37 L53 40 L49.3 41 Z',B,m=m)
    i.p('M54 70 C50 76 50 81 54 87 C58 81 58 76 54 70 Z',B)
    return scale(i,.86)
CH='M41 55 L50 64 L68 44'
def tbr(F,B):
    i=I(B); brackets(i,F,6); i.p(CH,None,F,8); return scale(i,.94)
def tp4(F,B):
    i=I(B); brackets(i,F)
    i.p('M37.5 46 L37.5 70',None,F,6.4); i.p(E(45,51.5,11),F); i.p('M39.8 52 L43.8 56 L50.8 47.6',None,B,3.2)
    i.p('M70 41.5 L61 56 L61 57.5 L74 57.5 M70 41.5 L70 66',None,F,5.6); return scale(i,.94)
def tlist(F,B):
    i=I(B)
    for n,y in enumerate((38,54,70)):
        i.p(f'M52 {y} L77 {y}',None,F,6)
        if n<2: i.p(f'M31 {y} L35.5 {y+4.5} L43 {y-4.5}',None,F,5)
        else: i.p(E(37,y,4.6),None,F,3.6)
    return i
def tbox(F,B):
    i=I(B); i.p(R(29,31,48,48,12),F); i.p('M41 55 L51 65 L80 32',None,B,14); i.p('M41 55 L51 65 L80 32',None,F,0.01)
    i.p('M41.5 53 L51 62.5 L80 30',None,F,6.4); return scale(i,.96)
def tnote(F,B):
    i=I(B)
    i.p('M36 29 L72 29 C76 29 79 32 79 36 L79 62 L62 79 L36 79 C32 79 29 76 29 72 L29 36 C29 32 32 29 36 29 Z',F)
    i.p('M81 62 L66 62 C63.5 62 62 63.5 62 66 L62 81',None,B,3.2)
    i.p(E(43.5,45,3.6,4.6),B); i.p(E(61.5,45,3.6,4.6),B); i.p('M41 59 L49 66 L59 55.5',None,B,4.6); return i
def tpen(F,B):
    i=I(B); M=rot(45)
    i.p(xf(R(46,20,16,9,4),M),F); i.p(xf('M46 32 L62 32 L62 69 L54 83 L46 69 Z',M),F,F,2)
    i.p(xf('M46 69 L62 69',M),None,B,2.6); i.p(xf('M54 36 L54 64',M),None,B,2.6)
    i.p('M32 40 L38 46 L49 33',None,F,5.4); return i
A=[('Динамит',dynamite),('Фитиль',fuse),('Бомба',bomb),('Череп',skull),('Злой кот',cat),('Феникс',phoenix)]
T=[('[ ✓ ]',tbr),('[p4] с галочкой',tp4),('Список',tlist),('Галочка',tbox),('Записка',tnote),('Карандаш',tpen)]
C=[('Чёрная на белом','#111113','#FFFFFF'),('Белая на чёрном','#FFFFFF','#0B0B0D'),('Светло-серая','#D7D7DC','#3B3B41'),('Тёмно-серая','#2B2B30','#B4B4BB'),('Сиреневая','#BEC2FF','#272B60'),('Розовая','#FFD8EE','#5E3C52')]
if __name__=='__main__':
    n=0;u=0
    def cell(fn,c,t=None,num=None):
        global u; u+=1
        return f'<div class=c>{sheet.svg("u%d"%u,fn(c[1],c[2]))}'+(f'<b><i>{num}</i>{t}</b>' if t else '')+'</div>'
    h=''
    for title,L in(('alarm [p4]',A),('to do [p4]',T)):
        h+=f'<h1>{title}</h1><div class=g>'
        for k,(t,f) in enumerate(L):
            n+=1; h+=cell(f,C[1],t,n)
        h+='</div>'
    h+='<h1>Цвета, на примере двух рисунков</h1><div class="g k">'
    for c in C: n+=1; h+=f'<div class=c><div class=pair>{sheet.svg("a%d"%n,dynamite(c[1],c[2]))}{sheet.svg("b%d"%n,tbr(c[1],c[2]))}</div><b><i>{n}</i>{c[0]}</b></div>'
    h+='</div>'
    open('mono.html','w').write('''<meta charset=utf8><style>*{box-sizing:border-box}body{margin:0;width:1080px;padding:30px 50px 50px;background:#8f93a3;font-family:"Noto Sans","DejaVu Sans",sans-serif;color:#0d0e14}
h1{font-size:38px;margin:26px 0 24px}.g{display:grid;grid-template-columns:repeat(3,1fr);gap:28px 30px}.c{text-align:center;font-size:25px}.c svg{width:220px;border-radius:64px;display:block;margin:0 auto 12px}
.pair{display:flex;gap:12px;justify-content:center}.pair svg{width:142px;border-radius:50%;margin:0 0 12px}i{font-style:normal;background:#0d0e14;color:#fff;border-radius:20px;padding:2px 13px;margin-right:9px}</style>'''+h)
