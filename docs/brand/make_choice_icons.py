"""Blender scenes of the app icons to choose from (T-740).

Needs Python 3.13 with bpy 5.2.6. Usage: scenes.py NAME OUT.png SIZE SAMPLES [w = banner view]
Names: aurora gold glass neon soft tv disc (night); chrome and prism are unused drafts.
The glow of neon and disc and the wordmark on the banners are added afterwards with Pillow.
"""
import bpy,sys,math,os
from math import pi,sin,cos
from mathutils import Vector
name,out=sys.argv[1],sys.argv[2]; res=int(sys.argv[3]); spp=int(sys.argv[4])
bpy.ops.wm.read_factory_settings(use_empty=True)
S=bpy.context.scene; C=S.collection
def hexc(h,a=1):
    v=[int(h[i:i+2],16)/255 for i in (1,3,5)]
    return tuple(x/12.92 if x<=.04045 else ((x+.055)/1.055)**2.4 for x in v)+(a,)
def mat(col='#ffffff',metal=0,rough=.4,trans=0,ior=1.45,coat=0,emit=None,es=0,sss=0,sheen=0,vcol=False,alpha=1):
    m=bpy.data.materials.new('m'); 
    try: m.use_nodes=True
    except Exception: pass
    b=next(n for n in m.node_tree.nodes if n.type=='BSDF_PRINCIPLED'); I=b.inputs
    I['Base Color'].default_value=hexc(col); I['Metallic'].default_value=metal; I['Roughness'].default_value=rough
    I['Transmission Weight'].default_value=trans; I['IOR'].default_value=ior; I['Coat Weight'].default_value=coat; I['Coat Roughness'].default_value=.04
    I['Subsurface Weight'].default_value=sss; I['Sheen Weight'].default_value=sheen
    if emit: I['Emission Color'].default_value=hexc(emit); I['Emission Strength'].default_value=es
    if vcol:
        n=m.node_tree.nodes.new('ShaderNodeVertexColor'); n.layer_name='c'
        m.node_tree.links.new(n.outputs[0],I['Base Color'])
        if es: m.node_tree.links.new(n.outputs[0],I['Emission Color']); I['Emission Strength'].default_value=es
    return m
def add(me,m,loc=(0,0,0),rot=(0,0,0),smooth=True):
    o=bpy.data.objects.new('o',me); C.objects.link(o); o.location=loc; o.rotation_euler=rot
    if m: me.materials.append(m)
    if smooth and hasattr(me,'polygons'):
        for p in me.polygons: p.use_smooth=True
    return o
def light(loc,size,power,col='#ffffff',target=(0,0,0),sy=None):
    l=bpy.data.lights.new('l','AREA'); l.energy=power; l.color=hexc(col)[:3]; l.size=size
    if sy: l.shape='RECTANGLE'; l.size_y=sy
    o=bpy.data.objects.new('l',l); C.objects.link(o); o.location=loc
    o.rotation_euler=(Vector(target)-Vector(loc)).to_track_quat('-Z','Y').to_euler(); o.visible_camera=False; return o
def world(col,s=1):
    w=bpy.data.worlds.new('w'); S.world=w
    try: w.use_nodes=True
    except Exception: pass
    b=next(n for n in w.node_tree.nodes if n.type=='BACKGROUND'); b.inputs[0].default_value=hexc(col); b.inputs[1].default_value=s
def studio(lo,hi,scale=2.2):
    """Light and dark bands around the object, so polished metal has something to reflect."""
    world('#000000'); T=S.world.node_tree; N=T.nodes; b=next(n for n in N if n.type=='BACKGROUND')
    c=N.new('ShaderNodeTexCoord'); w=N.new('ShaderNodeTexWave'); w.bands_direction='DIAGONAL'; w.inputs['Scale'].default_value=scale/3; w.inputs['Distortion'].default_value=1.5; w.inputs['Detail'].default_value=0
    r=N.new('ShaderNodeValToRGB'); r.color_ramp.elements[0].color=hexc(lo); r.color_ramp.elements[0].position=.25; r.color_ramp.elements[1].color=hexc(hi); r.color_ramp.elements[1].position=.8
    T.links.new(c.outputs['Generated'],w.inputs[0]); T.links.new(w.outputs[0],r.inputs[0]); T.links.new(r.outputs[0],b.inputs[0])
def roundpoly(P,r,n=24):
    out=[]
    for i,p in enumerate(P):
        p=Vector(p); a=(Vector(P[i-1])-p).normalized(); b=(Vector(P[(i+1)%len(P)])-p).normalized()
        h=math.acos(max(-1,min(1,a.dot(b))))/2; c=p+(a+b).normalized()*(r/sin(h)); t=r/math.tan(h)
        s=p+a*t-c; e=p+b*t-c; a0=math.atan2(s.y,s.x); d=(math.atan2(e.y,e.x)-a0+pi)%(2*pi)-pi
        out+=[(c.x+r*cos(a0+d*k/n),c.y+r*sin(a0+d*k/n)) for k in range(n+1)]
    return out
def tri(R,r,cx=0,cy=0): return roundpoly([(cx+R*cos(a),cy+R*sin(a)) for a in (0,2*pi/3,4*pi/3)],r)
def box(w,h,r,cx=0,cy=0): return roundpoly([(cx+w/2,cy+h/2),(cx-w/2,cy+h/2),(cx-w/2,cy-h/2),(cx+w/2,cy-h/2)],r)
def circ(R,n=128): return [(R*cos(2*pi*k/n),R*sin(2*pi*k/n)) for k in range(n)]
def slab(outlines,depth,bev,m,loc=(0,0,0),rot=(0,0,0)):
    """Solid plate with round edges; more than one outline = holes."""
    cu=bpy.data.curves.new('c','CURVE'); cu.dimensions='2D'; cu.fill_mode='BOTH'; cu.extrude=max(depth/2-bev,0); cu.bevel_depth=bev; cu.bevel_resolution=12; cu.offset=-bev
    for pts in outlines:
        s=cu.splines.new('POLY'); s.points.add(len(pts)-1); s.use_cyclic_u=True
        for i,p in enumerate(pts): s.points[i].co=(p[0],p[1],0,1)
    t=bpy.data.objects.new('t',cu); C.objects.link(t); bpy.context.view_layer.update()
    me=bpy.data.meshes.new_from_object(t.evaluated_get(bpy.context.evaluated_depsgraph_get())); bpy.data.objects.remove(t)
    o=add(me,m,loc,rot); w=o.modifiers.new('w','WELD'); w.merge_threshold=1e-4
    e=o.modifiers.new('e','EDGE_SPLIT'); e.split_angle=math.radians(35); return o
def tube(pts,r,m,cyc=True,loc=(0,0,0)):
    cu=bpy.data.curves.new('c','CURVE'); cu.dimensions='3D'; cu.bevel_depth=r; cu.bevel_resolution=12; cu.use_fill_caps=True
    s=cu.splines.new('POLY'); s.points.add(len(pts)-1); s.use_cyclic_u=cyc
    for i,p in enumerate(pts): s.points[i].co=(p[0],p[1],p[2] if len(p)>2 else 0,1)
    return add(cu,m,loc,smooth=False)
def ball(r,m,loc,sc=(1,1,1)):
    bpy.ops.mesh.primitive_uv_sphere_add(segments=96,ring_count=48,radius=r,location=loc); o=bpy.context.object; o.scale=sc; o.data.materials.append(m)
    for p in o.data.polygons: p.use_smooth=True
    return o
def grad(stops,t):
    t%=1; n=len(stops); i=int(t*n)%n; f=t*n-int(t*n); f=f*f*(3-2*f); a,b=hexc(stops[i]),hexc(stops[(i+1)%n]); return [a[k]*(1-f)+b[k]*f for k in range(4)]
def ribbon(m,R=1.3,a=.4,b=.17,stops=None,phase=0,turns=1.5,loc=(-.08,0,0)):
    """The band of the IPVIO mark: a rounded triangle whose flat profile turns over at every side."""
    N,M=720,64; V=[];F=[];col=[]
    def path(t):
        r=R*(1+.0*cos(3*t)); k=.115   # deltoid-like mix gives a soft triangle that points right
        return Vector((r*(cos(t)+k*cos(2*t)),r*(sin(t)-k*sin(2*t)),0))
    for i in range(N):
        t=2*pi*i/N; p=path(t); d=(path(t+1e-3)-path(t-1e-3)).normalized(); n=Vector((d.y,-d.x,0)); z=Vector((0,0,1)); w=turns*t+phase
        u=n*cos(w)+z*sin(w); v=-n*sin(w)+z*cos(w)
        for j in range(M):
            s=2*pi*j/M; V.append(p+u*a*math.copysign(abs(cos(s))**.85,cos(s))+v*b*math.copysign(abs(sin(s))**.85,sin(s)))
            if stops: col.append(grad(stops,i/N+.02*cos(s)))
    sh=M//2 if round(2*turns)%2 else 0
    for i in range(N):
        for j in range(M):
            e=0 if i<N-1 else sh; q=(i+1)%N
            F.append((i*M+j,q*M+(j+e)%M,q*M+(j+1+e)%M,i*M+(j+1)%M))
    me=bpy.data.meshes.new('r'); me.from_pydata(V,[],F); me.update()
    if stops:
        ca=me.color_attributes.new('c','FLOAT_COLOR','POINT')
        for i,c in enumerate(col): ca.data[i].color=c
    return add(me,m,loc)
def back(c1,c2,z=-1.2,glow=1.0,cx=0,cy=0,rad=4.2,lit=False):
    """Backdrop with a soft round gradient."""
    m=bpy.data.materials.new('b')
    try: m.use_nodes=True
    except Exception: pass
    N=m.node_tree.nodes; L=m.node_tree.links; o=next(n for n in N if n.type=='OUTPUT_MATERIAL')
    g=N.new('ShaderNodeTexCoord'); mp=N.new('ShaderNodeMapping'); mp.inputs['Location'].default_value=(-cx/rad,-cy/rad,0); mp.inputs['Scale'].default_value=(1/rad,1/rad,0)
    gr=N.new('ShaderNodeTexGradient'); gr.gradient_type='SPHERICAL'; r=N.new('ShaderNodeValToRGB'); r.color_ramp.interpolation='EASE'
    r.color_ramp.elements[0].color=hexc(c2); r.color_ramp.elements[1].color=hexc(c1)
    L.new(g.outputs['Object'],mp.inputs[0]); L.new(mp.outputs[0],gr.inputs[0]); L.new(gr.outputs[0],r.inputs[0])
    if lit:
        b=next(n for n in N if n.type=='BSDF_PRINCIPLED'); b.inputs['Roughness'].default_value=.6; L.new(r.outputs[0],b.inputs['Base Color'])
    else:
        e=N.new('ShaderNodeEmission'); e.inputs[1].default_value=glow; L.new(r.outputs[0],e.inputs[0]); L.new(e.outputs[0],o.inputs[0])
    me=bpy.data.meshes.new('p'); s=30; me.from_pydata([(-s,-s,0),(s,-s,0),(s,s,0),(-s,s,0)],[],[(0,1,2,3)]); return add(me,m,(0,0,z),smooth=False)

def chrome():
    back('#1b2030','#020308'); world('#0a0c14',.6)
    ribbon(mat('#f2f4fa',1,.05),phase=.4)
    light((-3,4,4),1.2,420,sy=5); light((4,1,3),1,260,'#7db4ff',sy=5); light((-2,-4,3),4,200,'#ff9ad5',sy=.8); light((0,0,7),2.5,120)
def gold():
    back('#241a0c','#050403',rad=3.4); studio('#6b4210','#fff2d0',.5)
    au=mat('#ffbe45',1,.2)
    slab([circ(1.7),circ(1.44)[::-1]],.4,.11,au,(0,0,0)); slab([tri(1.0,.2,-.08)],.6,.2,au,(0,0,.1))
    light((-3,4,5),1.8,300,'#fff4dc'); light((4,-1,3),1,140,'#ffb060',sy=5)
def glass():
    back('#ff6f91','#5a18c8',cx=1.3,cy=1.5,rad=5.2,z=-1.6); world('#ffffff',.5)
    slab([circ(1.0)],.5,.24,mat('#ff9a1f',0,.3,coat=1,emit='#ff8a10',es=.35),(.62,.68,-.9))
    slab([circ(.62)],.5,.24,mat('#ff3d9a',0,.3,coat=1,emit='#ff2f92',es=.4),(-.95,-.95,-.9))
    g=mat('#ffffff',0,.2,.9,1.18,coat=1,emit='#ffffff',es=.10)
    slab([box(2.75,2.75,.8)],.34,.15,g,(0,0,0)); slab([tri(.85,.2,-.1)],.3,.13,mat('#ffffff',0,.18,coat=1,emit='#ffffff',es=.35),(0,0,.35))
    light((-3,4,5),2.5,260); light((4,-2,4),1,120,'#ffd0f0',sy=5)
def neon():
    slab([box(30,30,1)],.2,.05,mat('#0d1230',0,.3,coat=.5),(0,0,-.6)); world('#101840',.2)
    tube(tri(1.06,.24,-.02),.085,mat('#ffffff',emit='#ff2f92',es=5),loc=(0,0,.05))
    tube(circ(1.6),.075,mat('#ffffff',emit='#12b8ff',es=4),loc=(0,0,.05))
def soft():
    back('#c9c4ff','#8d84f5',lit=True,z=-.75); world('#f0eeff',.5)
    slab([box(2.9,2.9,.95)],.8,.38,mat('#ffffff',0,.42),(0,0,-.25))
    slab([tri(1.12,.4,-.12)],.72,.3,mat('#5a35f0',0,.2,coat=.8),(0,0,.42))
    light((-3.5,4.5,6),2.5,400,'#fffaf4'); light((4,-3,5),4,60,'#c0b8ff')
def tv():
    back('#3fd0c9','#0c6f86',lit=True,z=-1.1); world('#c8f4ff',.45)
    rot=(-.10,.26,0); em=bpy.data.objects.new('e',None); C.objects.link(em)
    P=[slab([box(3.0,2.35,.62,0,-.22)],1.1,.3,mat('#ff6a3d',0,.28,coat=.6),(0,0,0)),
       slab([box(2.1,1.72,.5,-.3,-.22)],.24,.11,mat('#fff0dc',0,.35),(0,0,.55)),
       slab([box(1.78,1.4,.4,-.3,-.22)],.2,.09,mat('#0a1c33',0,.08,coat=1),(0,0,.62)),
       slab([tri(.46,.12,-.34,-.22)],.12,.05,mat('#ffffff',emit='#ffe9b8',es=1.6),(0,0,.74))]
    for y in (.38,-.12): P.append(ball(.17,mat('#fff0dc',0,.3),(1.1,y,.56),(1,1,.7)))
    for k in range(3): P.append(slab([box(.42,.075,.037,1.1,-.58-.15*k)],.1,.03,mat('#a8371a',0,.4),(0,0,.54)))
    am=mat('#fff0dc',.0,.3)
    for x,s in ((-.75,-1),(.72,1)):
        P.append(tube([(0,.9,0),(x,1.62,0)],.055,am,cyc=False)); P.append(ball(.14,mat('#ffd23f',0,.25,coat=.6),(x,1.62,0)))
        P.append(tube([(s*.85,-1.3,0),(s*1.0,-1.68,0)],.12,am,cyc=False))
    for o in P: o.parent=em
    em.rotation_euler=rot; em.scale=(.98,)*3
    light((-3.5,4.5,6),2.5,520,'#fff6e8'); light((4,-2,5),3,110,'#a0f0ff')
def prism():
    back('#141a3a','#04050f'); world('#8090c0',.12)
    for k,(c,z) in enumerate((('#7a2bff',-.55),('#ff2d87',0.0),('#ff9a2e',.55))):
        slab([tri(1.45,.36)],.26,.11,mat(c,0,.12,.55,1.25,coat=1,emit=c,es=.38),(-.55+.5*k,.0,z),(0,-.0,0))
    light((-3,4,5),2,300); light((4,2,4),.8,160,'#ffd0a0',sy=5); light((0,-4,3),4,80,'#8060ff',sy=.6)
def aurora():
    back('#1a1450','#05030f'); world('#6070b0',.25)
    ribbon(mat(rough=.2,coat=1,vcol=True,es=.35),phase=.4,stops=['#ff3d8b','#ff9b3d','#ffe14d','#35e0a1','#28a8ff','#8a4dff'],b=.19)
    light((-3,4,5),2,330); light((4,-1,4),1,150,'#b0c8ff',sy=5); light((0,0,7),2,60)
def disc():
    back('#23272e','#060709',z=-1.2,rad=3.8); world('#90a0c0',.10)
    slab([circ(1.72),circ(1.4)[::-1]],.5,.1,mat('#30343d',1,.26),(0,0,0))
    tube(circ(1.33),.035,mat('#ffffff',emit='#1fff8a',es=2.4),loc=(0,0,.12))
    slab([circ(1.28)],.3,.1,mat('#0a0b0e',.2,.22,coat=1),(0,0,-.05))
    slab([tri(.76,.18,-.06)],.24,.08,mat('#22e884',0,.3,emit='#1fff8a',es=.75),(0,0,.16))
    light((-3,4,4),1.5,300,sy=5); light((4,2,3),.8,140,'#a0c8ff',sy=5)
globals()[name]()
cam=bpy.data.cameras.new('c'); co=bpy.data.objects.new('c',cam); C.objects.link(co); co.location=(0,0,14); cam.lens=36*14/6; cam.sensor_width=36; S.camera=co; WIDE=len(sys.argv)>5
if WIDE: cam.lens=36*14/8.2; co.location.x=2.1
S.render.engine='CYCLES'; S.render.threads_mode='FIXED'; S.render.threads=1; S.cycles.samples=spp; S.cycles.use_denoising=True; S.cycles.max_bounces=12; S.cycles.transmission_bounces=10
S.cycles.sample_clamp_indirect=8
S.view_settings.view_transform='Standard' ; S.render.resolution_x=res; S.render.resolution_y=res*9//16 if WIDE else res; S.render.filepath=out; S.render.image_settings.file_format='PNG'
bpy.ops.render.render(write_still=True)
