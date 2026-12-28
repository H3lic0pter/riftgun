// Original 16 px art, 24 frames of the same star field in the pool and bottle.
import { png } from './pixel-png.mjs'
const base='src/main/resources/assets/riftgun/textures/'
const draw=(key,fn,n=1)=>png(base+key+'.png',16,16*n,(x,y)=>fn(x,y%16,Math.floor(y/16)))
function grid(key,palette,rows,fx,n=1){
  draw(key,(x,y,t)=>{
    const c=rows[y][x]
    return c=='*'?fx(x,y,t):palette[c]
  },n)
}
const noise=(x,y)=>(Math.imul(x+342,y+829)*3691^(x*199+y*31)*6721)>>>0
const dist=(x,y)=>Math.round(Math.hypot(x-7.5,y-7.5))
const palette={a:0x643535,b:0x994b26,c:0xe48a29,d:0xffce56,e:0xfff5b9,
  f:0x242544,g:0x55587c,h:0x96aac9,i:0xe6fcff,j:0x58536f,k:0x332947,l:0x776494}
const bottle=[
  '......aaaa......',
  '.....aeddca.....',
  '.....accbba.....',
  '....feeedccf....',
  '.....gfkkfg.....',
  '.....ih..hg.....',
  '....ih....hg....',
  '...ih......hg...',
  '..ih********hg..',
  '..i**********g..',
  '.fi**********hf.',
  '.fh**********hf.',
  '..gh********hg..',
  '...gh******hg...',
  '....ghhhhhgg....',
  '.....ffffgf.....']
function sky(x,y,t,cy=7.5){
  let a=t*Math.PI/12, dx=x-7.5,dy=y-cy
  let u=dx*Math.cos(a)-dy*Math.sin(a),v=dx*Math.sin(a)+dy*Math.cos(a)
  const stars=[[0,0],[-3,1],[3,-1],[2,2],[-2,-2],[4,3],[-4,-3],[5,-2],[-2,5],[1,-5]]
  for(const [i,[p,q]] of stars.entries()){
    if(Math.round(u-p)==0 && Math.round(v-q)==0) return [0xc3e6ff,0xfff7ca,0x8cafff,0xf2ffff][i%4]
  }
  let drift=Math.abs(v+.3*u+Math.sin(u*.7))
  if(drift<.55)return noise(x,y)%2?0x7a7bd1:0x586ac3
  return drift<1.5?0x39459a:drift<2.7?0x24296b:0x10183f
}
grid('item/last_night',palette,bottle,(x,y,t)=>sky(x,y,t,10.5),24)
grid('item/empty_night',palette,bottle,(x,y)=>x==9&&y==12||x==5&&y==11?0x8994b4:
   (y==13||x==11&&y==12?0x596584:null))
grid('item/artificial_sun',{...palette,m:0xffb62f,n:0xff8317,o:0xf95911,p:0xfff062},[
 '.......nm.......','...n...mm...n...','....m..pp..m....','...mnnmmmmnnm...',
 '...nmeeeeeeon...','...npeeeeeemo...','...mpeeeeepmn...','nmmppeeeeeepmmmn',
 'nmmppeeeeeepmmmn','...mpeeeeepmn...','...nmeeeeepno...','...nompppmnon...',
 '...mnnmmmmnnm...','....m..pp..m....','...n...mm...n...','.......nm.......'])
// Coarse cellular granules with a white-hot, irregular band across the cube.
const sunColors=[0xe9550a,0xfc7607,0xff9410,0xffb519,0xffce21,0xffe23d,0xffee72,0xfff7a0,0xfffbd1]
const coldColors=[0x291b2a,0x39202d,0x51212d,0x672128,0x872625,0xa0351c,0xc54b19,0xda6726,0xfc9030]
function sun(x,y,cold){
  const u=x+.5,v=y+.5
  const band=Math.abs(v-8-1.65*Math.sin((u-1)*Math.PI/7))
  const cell=noise(x>>1,y>>1)%7
  const heat=7.8-.79*band-.065*Math.abs(u-8)+(cell-3)*.47+(noise(x,y)%5-2)*.29
  return (cold?coldColors:sunColors)[Math.max(0,Math.min(8,Math.floor(heat)))]
}
for(const cold of [true,false])draw(cold?'block/cold_sun':'block/artificial_sun',(x,y)=>sun(x,y,cold))
grid('block/corona',{a:0xff7610,b:0xffa30a,c:0xffcb1b,d:0xffeb6b},[
 '................','.........a......','...aaabbb.......','..abbccccc......',
 '.abcc...ccd.....','.bc......cd.....','.bc...b..cd.....','.abc..bcccd.....',
 '..bc...bcd......','..abc...........','...abc.......b..','....bcc.........',
 '.....bcd........','......cdd.......','.......ddd......','........dd......'])
draw('block/solar_beam',(x,y)=>x%4==0?0xffc95c:0xffffdf)
const metal=[0x294341,0x31645d,0x448477,0x6bb09a,0x96c7a9]
const gold=[0x573832,0x98502d,0xc47733,0xeca743,0xffdf79]
const stone=[0x20202c,0x353142,0x474355,0x646074,0x888695]
function rim(x,y,p){
 const m=Math.min(x,y,15-x,15-y)
 if(m==0)return p[0]
 if(m==1)return x+y<16?p[4]:p[1]
 return p[2+noise(x,y)%2]
}
for(const id of ['solar_concentrator','dormant_lens','lens_cap'])draw('block/'+id,(x,y)=>{
 let r=dist(x,y),u=Math.min(x,15-x),v=Math.min(y,15-y)
 if(u==2 && v==2)return gold[4]
 if(r>7)return rim(x,y,metal)
 if(r==7)return metal[0]
 if(r==6)return gold[x+y<16?4:2]
 if(r==5)return gold[0]
 if(id=='lens_cap')return Math.min(u,v)==7?gold[3]:metal[1]
 if(id=='dormant_lens')return r>3?0x411e24:y+x<12?0xbc5731:0x782f20
 return r<=2?0xffffe4:r==3?0xffe361:0xff9825
})
// A single continuous 32px inlay spans the stepped footprint. A frame is four ticks.
const brass=[0x734025,0xb77735,0xe7ad50,0xffdf88]
const slate=[0x101125,0x1c2037,0x2a3048,0x404764,0x555d73]
draw('block/mirror_side',(x,y)=>slate[(y%4==0?3:y%4==1?2:1)+(noise(x>>1,y)%2)])
draw('block/mirror_clasp',(x,y)=>{
  let u=Math.min(x,15-x),v=Math.min(y,15-y)
  if(u>=5&&v>=4)return u+v>11?0x69bbad:0x286466
  if(u<2||v<2)return x+y<15?brass[3]:brass[0]
  return brass[1+(noise(x>>2,y>>2)%2)]
})
// Right half of each row from the hand-drawn star's center to its tip.
const mirrorStar=[
  [0xfffadc,0xfffadc,0xfff7cd,0xfff7cd,0xffdc91],
  [0xfffadc,0xfffadc,0xffdc91],
  [0xfffadc,0xfff7cd],
  [0xfffadc],
  [0xffdc91]
]
function mirror(x,y,t,faded){
  let u=Math.min(x,31-x),v=Math.min(y,31-y),k=Math.min(u,v,u+v-6)
  if(k<=0)return slate[x+y<31?3:1]
  if(k==1)return slate[2+noise(x>>1,y>>1)%2]
  if(k==2)return u+v==8?0x4ca899:brass[(x+y<30?2:1)+noise(x>>1,y>>1)%2]
  if(k==3)return 0x111323
  if(faded)return [0x1c2433,0x283345,0x303c50,0x3a485b][Math.floor((x+y*2)/6)%4]
  const point=mirrorStar[Math.abs(y-13)]?.[Math.abs(x-22)]
  if(point)return point
  const a=t*Math.PI/12
  if((x==10&&Math.abs(y-11)<3)||(y==11&&Math.abs(x-10)<3))
    return Math.abs(x-10)+Math.abs(y-11)<2?0xfffadc:Math.cos(a)>.2?0xffde94:0xb3bcfc
  for(const [px,py,phase] of [[14,6,0],[6,14,2],[23,19,4],[13,21,6],[19,25,8],[17,16,10],[8,23,12],[15,10,16]])
    if(px==x&&py==y)return [0x707ddb,0xaac7ff,0xffe4ae][Math.round(1+Math.sin(a+phase))]
  const dx=Math.round(1.6*Math.sin(a))
  for(const [p,q] of [[6+dx,17],[22-dx,23]]){
    let h=y-q, w=x-p
    if(h<=1&&h>=-2&&Math.abs(w)<[2,4,6,9][h+2] && w>-6)
      return [0x6877d5,0x515bb9,0x3847a1,0x293581][h+2]
  }
  return [0x0a1030,0x101644,0x141f59,0x182769,0x213079][Math.min(4,Math.floor((y+noise(x>>2,y>>2)%4)/7))]
}
for(const faded of [true,false])png(base+'block/'+(faded?'faded_star_mirror':'star_mirror')+'.png',32,32*(faded?1:24),
 (x,y)=>mirror(x,y%32,Math.floor(y/32),faded))
grid('map/decorations/lighthouse',{
  k:0x000000,r:0x953b29,s:0x60291f,g:0xd69a39,o:0x9d5723,
  w:0xb8ad94,h:0x817968,b:0x48434a
},[
 '................','.......kk.......','......krsk......','.....krrrsk.....',
 '....kkkkkkkk....','....kggggook....','....kkbbbbkk....','.....kwwhhk.....',
 '.....krrssk.....','.....krrssk.....','....kwwwhhhk....','....kwwwhhhk....',
 '....krrrsssk....','...kbbbbbbbbk...','...kkkkkkkkkk...','................'])

png(base+'block/reflection.png',32,32,(x,y)=>{
  const u=Math.min(x,31-x),v=Math.min(y,31-y)
  if(u+v<6)return null
  if(u<4&&v>=12||v<4&&u>=12)return null
  const c=mirror(x,y,0,false)
  if(c==0xfff7cd||c==0xffdc91||c==0xfffadc)return c
  if(Math.min(u,v,u+v-6)==2)return c
  if(x==10&&Math.abs(y-11)<=2||y==11&&Math.abs(x-10)<=2)return 0xcde1ff
  return null
})

// Independent of the stationary star and gold inlay below the water.
draw('block/star_projection',(x,y)=>{
  const r=dist(x,y)
  if(r>=8)return null
  if((x==5 && y>=4 && y<=8)||(y==6 && x>=3 && x<=7))return 0xfffbdb
  if((x==10 && y>=9 && y<=11)||(y==10 && x>=9 && x<=11))return 0xbdefff
  if([[8,3],[12,5],[3,10],[6,12],[12,8]].some(([u,v])=>x==u&&y==v))return 0xfbde92
  if(r==7)return noise(x,y)%4==0?0x6687e8:null
  const d=Math.abs(y-8+Math.sin(x*.46)*2)
  return d<=1?0x4a559f:d<=2?0x272276:0x0a1038
})
