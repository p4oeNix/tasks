from icons import *
import html
def svg(k,i,clip=True):
    defs='';b=''
    n=0
    def f(c):
        nonlocal defs,n
        if c is None: return 'none'
        if isinstance(c,tuple):
            n+=1;id=f'{k}{n}'
            defs+=f'<linearGradient id="{id}" gradientUnits="userSpaceOnUse" x1="{c[1]}" y1="{c[2]}" x2="{c[3]}" y2="{c[4]}">'+''.join(f'<stop offset="{o}" stop-color="{q}"/>' for o,q in c[5])+'</linearGradient>'
            return f'url(#{id})'
        return c
    b+=f'<path d="{full}" fill="{f(i.bg)}"/>'
    for d,fi,st,w in i.items: b+=f'<path d="{d}" fill="{f(fi)}" stroke="{st or "none"}" stroke-width="{w}" stroke-linecap="round" stroke-linejoin="round"/>'
    return f'<svg viewBox="18 18 72 72"><defs>{defs}</defs>{b}</svg>'
if __name__=='__main__':
    c=''.join(f'<div class=c>{svg(k,i)}<b>{n}. {t}</b></div>' for n,(k,(t,i)) in enumerate(icons.items(),1))
    s=''.join(svg('s'+k,i) for k,(t,i) in icons.items())
    open('sheet.html','w').write('''<meta charset=utf8><style>body{margin:0;background:#ECEAF1;font-family:"Noto Sans","DejaVu Sans",sans-serif;color:#17121F;width:1080px;padding:44px 0}
.g{display:grid;grid-template-columns:repeat(3,1fr);gap:40px 20px;padding:0 50px}.c{text-align:center;font-size:27px}.c svg{width:250px;border-radius:72px;display:block;margin:0 auto 14px}
.s{margin:48px 50px 0;padding:26px;border-radius:40px;background:#2b3350;display:grid;grid-template-columns:repeat(6,1fr);gap:22px;justify-items:center}.s svg{width:96px;border-radius:50%}</style><div class=g>'''+c+'</div><div class=s>'+s+'</div>')
