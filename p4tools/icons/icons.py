import re,math
K=0.5522847
INK='#17121F'
class I:
    def __init__(s,bg): s.bg=bg; s.items=[]
    def p(s,d,fill=None,st=None,w=0,m=None):
        if m: d=xf(d,m); w*=math.sqrt(abs(m[0]*m[3]-m[1]*m[2]))
        s.items.append((d,fill,st,w)); return s
def xf(d,m):
    a,b,c,e,f,g=m; out=[]
    for cmd,args in re.findall(r'([MLCQZ])([^MLCQZ]*)',d):
        n=[float(x) for x in re.findall(r'-?\d*\.?\d+',args)]
        o=[]
        for i in range(0,len(n),2):
            x,y=n[i],n[i+1]; o+=['%.2f'%(a*x+c*y+f),'%.2f'%(b*x+e*y+g)]
        out.append(cmd+' '.join(o))
    return ' '.join(out)
def E(x,y,rx,ry=None):
    ry=ry or rx;k=K
    return f'M{x-rx} {y} C{x-rx} {y-k*ry} {x-k*rx} {y-ry} {x} {y-ry} C{x+k*rx} {y-ry} {x+rx} {y-k*ry} {x+rx} {y} C{x+rx} {y+k*ry} {x+k*rx} {y+ry} {x} {y+ry} C{x-k*rx} {y+ry} {x-rx} {y+k*ry} {x-rx} {y} Z'
def R(x,y,w,h,r):
    k=r*(1-K);X=x+w;Y=y+h
    return f'M{x+r} {y} L{X-r} {y} C{X-k} {y} {X} {y+k} {X} {y+r} L{X} {Y-r} C{X} {Y-k} {X-k} {Y} {X-r} {Y} L{x+r} {Y} C{x+k} {Y} {x} {Y-k} {x} {Y-r} L{x} {y+r} C{x} {y+k} {x+k} {y} {x+r} {y} Z'
def heart(x,y,s,m=(1,0,0,1)):
    d='M0 0.95 C-0.55 0.5 -1 0.1 -1 -0.35 C-1 -0.72 -0.72 -0.95 -0.45 -0.95 C-0.22 -0.95 -0.07 -0.8 0 -0.62 C0.07 -0.8 0.22 -0.95 0.45 -0.95 C0.72 -0.95 1 -0.72 1 -0.35 C1 0.1 0.55 0.5 0 0.95 Z'
    return xf(d,(m[0]*s,m[1]*s,m[2]*s,m[3]*s,x,y))
def rot(deg,cx=54,cy=54,s=1):
    t=math.radians(deg);c=math.cos(t)*s;n=math.sin(t)*s
    return (c,n,-n,c,cx-c*cx+n*cy,cy-n*cx-c*cy)
MIR=(-1,0,0,1,108,0)
def lin(x1,y1,x2,y2,*stops): return ('lin',x1,y1,x2,y2,stops)
def star(cx,cy,n,r1,r2,off=0):
    pts=[]
    for i in range(2*n):
        r=r1 if i%2==0 else r2; t=math.pi*i/n-math.pi/2+off
        pts.append('%.2f %.2f'%(cx+r*math.cos(t),cy+r*math.sin(t)))
    return 'M'+' L'.join(pts)+' Z'
full='M0 0 L108 0 L108 108 L0 108 Z'
O=2.6
icons={}
def add(k,title,i,s=1,cy=54):
    if s!=1: i.items=[(d,f,st,w) if d.startswith('M54.00 -') else (xf(d,(s,0,0,s,54-54*s,cy-cy*s)),f,st,w*s) for d,f,st,w in i.items]
    icons[k]=(title,i)

i=I('#FFC31F')
i.p(star(54,54,14,90,34),'#FFD65A')
for d in ('M43 42 C36 36 37 25 44 27 C46 20 55 19 56 26 C61 21 69 25 67 32 C66 38 62 42 58 44 Z',): i.p(d,'#F0323C',INK,O)
i.p('M28 100 C31 82 32 68 35 55 C38 42 48 37 57 38 C68 39 74 47 73 57 C72 68 74 84 80 100 Z','#FFFFFF',INK,O)
i.p('M69 62 C76 63 78 70 75 76 C73 80 67 79 66 74 C65 70 66 65 69 62 Z','#F0323C',INK,O)
i.p('M68 57 L83 66 C80 70 72 69 66 65 Z','#F07A12',INK,O)
i.p('M67 46 C75 42 84 42 90 47 C84 53 76 57 67 58 Z','#FF9A1F',INK,O)
i.p(E(60.5,48.5,5.2),'#FFFFFF',INK,2.2); i.p(E(62.2,48.8,2),INK)
i.p('M54 42.5 L65 44.5',None,INK,2.8)
i.p('M44 58 C40 42 43 31 55 30',None,INK,7); i.p('M44 58 C40 42 43 31 55 30',None,'#2F6BFF',3)
i.p(R(35.5,51,14,20,6.5),'#2F6BFF',INK,O); i.p(R(39.5,55,6,12,3),'#8FB2FF')
add('rooster','Петух',i,.93,90)

i=I(lin(54,10,54,98,(0,'#2A0F4F'),(1,'#0D0620')))
w='M55 70 C40 70 26 60 22 38 C27 44 32 47 36 47 C30 41 28 33 30 24 C34 33 40 39 45 42 C42 37 42 31 44 26 C46 36 51 43 55 48 Z'
g=lin(54,22,54,74,(0,'#FFD83D'),(.5,'#FF7A1A'),(1,'#F0205A'))
for m in (None,MIR): i.p(w,g,m=m)
w2='M55 66 C44 65 35 59 31 50 C37 53 42 53 45 52 C42 49 40 45 40 41 C45 46 50 50 55 52 Z'
for m in (None,MIR): i.p(w2,'#FFE98A',m=m)
t='M54 62 C46 70 42 76 43 84 C46 81 48 80 49 80 C49 86 51 90 54 94 C57 90 59 86 59 80 C60 80 62 81 65 84 C66 76 62 70 54 62 Z'
i.p(t,lin(54,60,54,94,(0,'#FFB02E'),(1,'#F0205A')))
i.p('M54 68 C50 74 50 80 54 86 C58 80 58 74 54 68 Z','#FFE98A')
i.p('M54 24 C52 28 50 30 50 34 C45 38 46 44 48 48 C46 56 47 64 54 70 C61 64 62 56 60 48 C62 44 63 38 58 34 C58 30 56 28 54 24 Z',lin(54,26,54,70,(0,'#FFF3B8'),(1,'#FF9A1F')))
i.p('M51 42 L54 50 L57 42 Z','#C2184B')
for m in (None,MIR): i.p('M48.6 37.5 L53 40.2 L49.6 41 Z','#2A0F4F',m=m)
add('phoenix','Феникс',i)

i=I(lin(54,14,54,72,(0,'#3B1C8C'),(.55,'#F0447E'),(1,'#FFB347')))
i.p(star(54,60,12,60,31,.13),'#FFD257')
i.p(E(54,58,27),INK)
for r in (23,19,15): i.p(E(54,58,r),None,'#5A4B78',1.3)
i.p(E(54,58,11),'#FF4D5E'); i.p(E(54,58,3),'#FFF1C9')
i.p('M38.5 42.5 C41 40 44 38 47 37','' or None,'#FFFFFF',2.4)
wave=lambda y,a:f'M0 {y} C6 {y-a} 12 {y-a} 18 {y} C24 {y+a} 30 {y+a} 36 {y} C42 {y-a} 48 {y-a} 54 {y} C60 {y+a} 66 {y+a} 72 {y} C78 {y-a} 84 {y-a} 90 {y} C96 {y+a} 102 {y+a} 108 {y} L108 108 L0 108 Z'
i.p(wave(66,4),'#22C7D6'); i.p(xf(wave(73,4),(1,0,0,1,-9,0))+' M90 73 L108 73 L108 108 L90 108 Z','#1487C9'); i.p(wave(81,4),'#1B3F9C')
add('vinyl','Рассвет',i)

i=I('#7A2BF5')
for m in (None,MIR):
    i.p('M38 40 L31 30',None,INK,6,m=m)
    i.p(xf('M20 31 C20 21 36 21 36 31 Z',rot(-38,28,28)),'#FFC31F',INK,O,m=m)
i.p('M25 100 C24 74 26 34 54 34 C82 34 84 74 83 100 Z','#9BEB2E',INK,O)
i.p(E(54,49,12.5),'#FFFFFF',INK,O)
for d in ('M43.5 47 L48 48.5','M45 55 L49 53','M64.5 46 L60.5 48','M63 56 L59.5 53'): i.p(d,None,'#F0323C',1.3)
i.p(E(54,50,6.3),'#FF4D5E'); i.p(E(54,50,3.4),INK); i.p(E(56.3,47.6,1.5),'#FFFFFF')
i.p('M33 67 C46 70 62 70 75 67 C76 82 68 90 54 90 C40 90 32 82 33 67 Z','#4A0F2B',INK,O)
i.p('M43 84 C46 77 62 77 65 84 C62 89 46 89 43 84 Z','#FF5C8A')
i.p('M36 68 L41 76 L45.5 69 L50 77 L54 69.5 L58 77 L62.5 69 L67 76 L72 68 C62 70 46 70 36 68 Z','#FFFFFF',INK,1.4)
add('monster','Монстр',i,.87,78)

i=I('#FF86B3')
i.p('M29 60 C27 36 38 25 54 25 C70 25 81 36 79 60',None,INK,8); i.p('M29 60 C27 36 38 25 54 25 C70 25 81 36 79 60',None,'#FFE14D',3.4)
i.p('M33 58 L32 33 L45 42 C51 40 57 40 63 42 L76 33 L75 58 C77 74 66 81 54 81 C42 81 31 74 33 58 Z','#2A2438',INK,O)
for m in (None,MIR): i.p('M35.5 38.5 L42 43.5 L36.5 48 Z','#FF86B3',m=m)
i.p(E(44.5,58,6.6),'#C8FF3D'); i.p(E(44.5,58,1.9,5.2),INK)
i.p('M37 52.5 L51 55',None,'#2A2438',4)
i.p('M58 59 C61 62.5 67 62.5 70 59',None,'#C8FF3D',2.6)
i.p('M51.5 65 L56.5 65 L54 68 Z','#FF86B3')
i.p('M57 72.2 L61 73.6 L57.8 77 Z','#FFFFFF')
i.p('M47 74 C50 70.6 58 70.6 61 74',None,'#FFFFFF',2.2)
for m in (None,MIR): i.p(R(22,51,13,20,6),'#FFE14D',INK,O,m=m)
add('cat','Злой кот',i)

i=I('#FF2F55')
i.p('M54 84 L80 70 L92 80 L66 96 Z','#D11A3F')
c=math.cos(math.pi/6);sd=27
T=(c,.5,-c,.5,54,27);L=(c,.5,0,1,54-c*sd,27+sd/2);Rr=(c,-.5,0,1,54,27+sd)
sq=f'M0 0 L{sd} 0 L{sd} {sd} L0 {sd} Z'
for m,f in ((T,'#FFFFFF'),(L,'#FFE3E8'),(Rr,'#FFC2CD')): i.p(xf(sq,m),f,INK,O)
def hh(m,u,v,s): i.p(xf(heart(u,v,s),m),'#FF2F55')
hh(T,13.5,13.5,7.5)
for u,v in((8,8),(19,19)): hh(L,u,v,4.8)
for u,v in((6.8,6.8),(13.5,13.5),(20.2,20.2)): hh(Rr,u,v,4)
add('dice','Кубик с лайками',i)

def mark(i,m,c,hole,br=True,w=1):
    if br:
        for q in (None,MIR): i.p(xf('M33 37 L26 37 L26 71 L33 71',q or (1,0,0,1,0,0)),None,c,5.5*w,m=m)
    i.p('M38.5 46 L38.5 68',None,c,6.5*w,m=m); i.p(E(44.5,51.5,9.3),c,m=m); i.p('M41.8 46.8 L49.8 51.5 L41.8 56.2 Z',hole,m=m)
    i.p('M67 42 L58.5 55.5 L58.5 57 L71.5 57 M67 42 L67 65',None,c,5.6*w,m=m)
def sc(s,x,y): return (s,0,0,s,x-54*s,y-54*s)
SEG={'0':'abcdef','4':'fgbc','1':'bc','7':'abc','3':'abgcd','5':'afgcd','2':'abged'}
def seg(i,x,y,w,h,ch,c,sw):
    P={'a':(0,0,1,0),'b':(1,0,1,.5),'c':(1,.5,1,1),'d':(0,1,1,1),'e':(0,.5,0,1),'f':(0,0,0,.5),'g':(0,.5,1,.5)}
    for s in SEG[ch]:
        a,b,e,f=P[s]; i.p(f'M{x+a*w:.2f} {y+b*h:.2f} L{x+e*w:.2f} {y+f*h:.2f}',None,c,sw)
# A dynamite
i=I('#FFC31F'); i.p(star(54,54,14,90,34),'#FFD65A')
i.p('M38 28 C34 16 48 15 50 27',None,INK,5); i.p('M38 28 C34 16 48 15 50 27',None,'#2F6BFF',2.4)
i.p('M58 28 C60 15 74 16 70 28',None,INK,5); i.p('M58 28 C60 15 74 16 70 28',None,'#3BD23B',2.4)
for x in (29,46,63):
    i.p(R(x,25,16.5,58,4),'#F0323C',INK,O); i.p(f'M{x+4.5} 30 L{x+4.5} 78',None,'#FF8088',2)
i.p(R(22,32,64,44,5),'#2B2639',INK,O)
i.p(R(26,36,56,36,2.5),'#0C1A10')
i.p(R(26,36,56,36,2.5),None,'#4A4560',1.4)
mark(i,sc(.58,54,49.5),'#CCFF00','#0C1A10')
x0=41
for ch,x in(('0',41),('0',48),('0',56.2),('4',63.2)): seg(i,x,63.4,4.2,5.4,ch,'#FF3B30',1.5)
i.p(E(54.2,65,.9),'#FF3B30'); i.p(E(54.2,67.6,.9),'#FF3B30')
add('dynamite','[p4] Динамит',i,.92)
# B round bomb
i=I('#7A2BF5'); i.p(star(54,54,12,90,40,.1),'#8D47FF')
i.p('M67 33 C71 25 77 25 80 30',None,INK,5.4); i.p('M67 33 C71 25 77 25 80 30',None,'#F2E2BD',2.6)
i.p(star(80,32,8,8.5,4),'#FFE14D',INK,1.8); i.p(E(80,32,2.2),'#FFFFFF')
i.p(xf(R(58,31,14,9,2),rot(32,65,36)),'#4A4560',INK,O)
i.p(E(52,58,28),'#2B2639',INK,O)
i.p('M31 50 C33 43 38 38 44 35.5',None,'#8C84A8',3)
i.p(R(28.5,46,47,26,4),'#0C1A10','#4A4560',1.8)
mark(i,sc(.62,52,59),'#CCFF00','#0C1A10')
add('p4bomb','[p4] Бомба',i,.92)
# C bomb in the letter
i=I('#CCFF00')
for m in (None,MIR): i.p('M32.5 36 L25.5 36 L25.5 72 L32.5 72',None,INK,5.2,m=m)
i.p('M36.5 47 L36.5 70',None,INK,6.4)
i.p('M50 43 C52 36 57 34 60 37.5',None,INK,3)
i.p(xf(R(45.5,40,8,5,1),rot(25,49.5,42.5)),INK)
i.p(E(44.5,53,11),INK)
i.p('M38 50.5 C39 47.5 41 46 43.5 45.5',None,'#FFFFFF',1.9)
i.p('M42 48.6 L50 53.2 L42 57.8 Z','#FF3B30')
i.p(star(61,37.5,8,6.6,3),'#FF3B30'); i.p(E(61,37.5,2),'#FFE14D')
i.p('M71 47 L62.5 59.5 L62.5 61 L74.5 61 M71 47 L71 69',None,INK,5.4)
add('p4fuse','[p4] Фитиль',i,.93)

i=I('#15131C')
i.p(star(54,54,9,80,38,.2),'#201C2C')
i.p('M29 58 C26 34 38 24 54 24 C70 24 82 34 79 58',None,'#FF5A1F',5.5)
i.p('M33 54 C33 38 42 31 54 31 C66 31 75 38 75 54 C75 61 72 65 67 68 L67 79 C67 82 65 83 62 83 L46 83 C43 83 41 82 41 79 L41 68 C36 65 33 61 33 54 Z','#F6EEDC')
for m in (None,MIR): i.p('M38 53 C40 49 47 50 50 54 C51 60 48 64 43 64 C38 64 36 58 38 53 Z','#15131C',m=m)
i.p(E(44.5,57.5,2.2),'#FF5A1F'); i.p(E(63.5,57.5,2.2),'#FF5A1F')
i.p('M54 63 L50.5 70 L57.5 70 Z','#15131C')
for x in (47,54,61): i.p(f'M{x} 75 L{x} 83',None,'#15131C',2)
i.p('M60 31.5 L57.5 37 L61.5 40 L59 45',None,'#15131C',1.8)
for m in (None,MIR): i.p(R(23,48,11,22,5),'#FF5A1F',m=m); i.p(R(26,52,3,14,1.5),'#FFB08F',m=m)
add('skull','Череп',i)

i=I('#2FC1F5')
egg='M36 31 C44 21 58 26 65 29 C75 32 86 37 85 50 C84 59 89 66 81 75 C73 84 63 77 54 81 C44 86 30 85 25 74 C21 65 28 60 25 50 C23 41 30 38 36 31 Z'
i.p(xf(egg,(1,0,0,1,2,3)),'#1896CC'); i.p(egg,'#FFFFFF',INK,O)
i.p(E(54,54,18),'#FFB81C',INK,O)
i.p('M41 48 C43 43 47 40.5 51 40',None,'#FFE9A6',3)
for m in (None,MIR): i.p('M43.5 53 C45.5 56 49 56 51 53',None,INK,2.5,m=m)
i.p(E(54,62.5,3,3.8),INK)
for m in (None,MIR): i.p(E(43.5,60,2.6,1.8),'#FF7A5C',m=m)
add('egg','Яичница',i)

i=I('#0FB5A0')
M=rot(-10)
i.p(xf(R(24,35,60,41,6),M),'#FF6B4A',INK,O)
i.p(xf(R(29.5,40,49,24,4),M),'#FFF1D6',INK,2.2)
i.p(xf('M31 45 L77 45',M),None,'#FFC31F',2.6)
for x in (42,66):
    i.p(xf(E(x,53,7),M),INK); i.p(xf(E(x+1.5,52,3),M),'#FFFFFF')
i.p(xf('M49.5 56 C51 60 57 60 58.5 56',M),None,INK,2.2)
i.p(xf('M39 76 L42 68 L66 68 L69 76 Z',M),'#D94B2E',INK,2.2)
for x in (48,60): i.p(xf(E(x,72,1.4),M),INK)
add('cassette','Кассета',i,.92)

i=I(lin(54,14,54,94,(0,'#131A4F'),(1,'#4527A0')))
for x,y,r in((30,32,1.2),(80,36,1.5),(27,60,1.4),(83,63,1.1),(40,24,1),(70,24,1)): i.p(E(x,y,r),'#FFFFFF')
i.p('M43 50 L65 50 L79 94 L29 94 Z',lin(54,50,54,94,(0,'#FFF27A'),(1,'#F5C542')))
i.p(xf(heart(54,72,10),rot(-12,54,72)),'#FF2F6D',INK,O)
i.p('M40 44 C40 27 68 27 68 44 Z','#8DF0FF',INK,O)
i.p(E(54,39.5,5,5.5),'#7BE03A'); i.p(E(52,39,1.3,1.8),INK); i.p(E(56,39,1.3,1.8),INK)
i.p('M25 48 C28 41 42 41 54 41 C66 41 80 41 83 48 C80 56 66 57 54 57 C42 57 28 56 25 48 Z','#C9CEE8',INK,O)
for x,y,c0 in((35,49,'#FF5A5F'),(47.5,51,'#FFC31F'),(60.5,51,'#22D3A0'),(73,49,'#FF5A5F')): i.p(E(x,y,2.3),c0)
add('ufo','НЛО',i)

i=I('#FF6A1A')
i.p(star(54,54,11,88,42,.1),'#FF8B3D')
i.p('M64 36 C68 28 74 26 78 31',None,INK,5.4); i.p('M64 36 C68 28 74 26 78 31',None,'#F2E2BD',2.6)
i.p(star(79,33,8,9.5,4.5),'#FFE14D',INK,1.8); i.p(E(79,33,2.4),'#FFFFFF')
i.p(xf(R(56,33,14,9,2),rot(30,63,38)),'#4A4560',INK,O)
i.p(E(51,60,24),'#2B2639',INK,O)
i.p('M34 54 C36 47 40 43 46 41',None,'#8C84A8',3.2)
i.p(E(44,59,5.6,6.4),'#FFFFFF'); i.p(E(60,59,5.6,6.4),'#FFFFFF')
i.p(E(46,60,2.5),INK); i.p(E(58,60,2.5),INK)
i.p('M37 50.5 L49 55',None,'#FFE14D',3); i.p('M67 50.5 L55 55',None,'#FFE14D',3)
i.p('M41 70 C46 77 57 77 63 69 C58 71 47 72 41 70 Z','#FFFFFF')
add('bomb','Бомба',i,.93)
