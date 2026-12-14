# Steps the statements of EnderDyeButton / BlockEnderChest.rayTrace (1.1.1) to get the button boxes.
import math
def rot(v, p, axis, ang):
    # quaternion rotation about axis through point p == Rodrigues
    x,y,z=[v[i]-p[i] for i in range(3)]; ax,ay,az=axis; c=math.cos(ang); s=math.sin(ang)
    d=ax*x+ay*y+az*z
    cx,cy,cz=(ay*z-az*y, az*x-ax*z, ax*y-ay*x)
    r=(x*c+cx*s+ax*d*(1-c), y*c+cy*s+ay*d*(1-c), z*c+cz*s+az*d*(1-c))
    return tuple(r[i]+p[i] for i in range(3))
def button(i):
    vs=[(0,-.25,-.0625),(.125,-.25,-.0625),(.125,-.25,0),(0,-.25,0),(0,0,-.0625),(.125,0,-.0625),(.125,0,0),(0,0,0)]
    vs=[(x+.25+.1875*i,y-.375,z+.9375) for x,y,z in vs]
    return [rot(v,(0,0,0),(1,0,0),-1.570795) for v in vs]
def lid_rad(a): a=1-a; a=1-a*a*a; return a*3.141593*-0.5
def box(i, meta, lid):
    vs=[rot(v,(0,.5625,.0625),(1,0,0),lid_rad(lid)) for v in button(i)]
    vs=[rot(v,(.5,0,.5),(0,1,0),meta*-0.5*3.14159) for v in vs]
    mn=min(vs,key=sum); mx=max(vs,key=sum)
    return [round(c,4) for c in mn],[round(c,4) for c in mx]
for meta in range(4):
    for i in range(3): print('meta',meta,'button',i,'closed',box(i,meta,0.0))
for i in range(3): print('meta 0 button',i,'lid 1.0',box(i,0,1.0),'lid 0.5',box(i,0,0.5))
