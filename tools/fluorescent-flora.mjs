// Node 22+. Original 16 px sprites. Default output is an isolated preview.
// Pass --install only to replace the live flora sprites and contact sheet.
import { mkdirSync, writeFileSync } from 'node:fs'
import { deflateSync, crc32 } from 'node:zlib'
import { dirname } from 'node:path'
const install = process.argv.includes('--install')
const out = install ? 'versions/1.21.1/src/main/resources/assets/riftgun/textures/block/' : 'build/flora-art/'
function write(path, bytes) {
  mkdirSync(dirname(path),{recursive:true})
  writeFileSync(path,bytes)
}
const word = n => { const b=Buffer.alloc(4); b.writeUInt32BE(n); return b }
function chunk(type,data) {
  const payload = Buffer.concat([Buffer.from(type),data])
  return Buffer.concat([word(data.length),payload,word(crc32(payload))])
}
function png(path,w,h,pixel) {
  const raw = Buffer.alloc((w*4+1)*h)
  for(let y=0;y<h;y++) for(let x=0;x<w;x++) {
    const c=pixel(x,y)
    if(c!=null) raw.writeUInt32BE(c*256+255,y*(w*4+1)+1+x*4)
  }
  write(path,Buffer.concat([Buffer.from('89504e470d0a1a0a','hex'),
    chunk('IHDR',Buffer.concat([word(w),word(h),Buffer.from([8,6,0,0,0])])),
    chunk('IDAT',deflateSync(raw)),chunk('IEND',Buffer.alloc(0))]))
}

// Symbols at the upper end of each ramp are also the source for the emissive layer.
// Colour travels from cool blue-green occlusion through leaf green to a citrus light.
const palette = {
  o:0x132930, a:0x193e39, b:0x21604b, c:0x398045, d:0x5fa331, e:0x8ed329,
  f:0xbafa32, g:0xd6ff53, h:0xfbffb3, i:0xfcffed,
  t:0x294846, u:0x497167, v:0x7fa083, w:0xb6ce92, x:0xeaf1b1,
  j:0x337556, k:0x54ba68, l:0x9bef82, m:0xc7ffc0, n:0x347662
}
// Continuous nylium in a narrow band of midtones. All four tops are opaque.
const turf = {
  a:0x285339, b:0x305e3b, c:0x346438, d:0x3c6c3b, e:0x47733e, f:0x4f7a3e
}

// Keep the original silhouette and emissive colours. Only the lower stem
// symbols change palette, so even the shortest cap retains its green rim.
const leaf = {a:0x24472c,b:0x38662f,c:0x528433,j:0x498035,k:0x7db73c}
const collar = {
  a:turf.a,b:turf.c,c:turf.f,d:0x669532,j:turf.e,k:0x709d39,
  t:0x325637,u:0x577844,v:0x84a660,w:0xb9cd82,x:0xdfee9f
}
const root = {
  a:turf.a,b:turf.b,c:turf.d,d:turf.f,j:turf.d,k:turf.f,
  t:turf.a,u:turf.c,v:turf.e,w:0x6b9045
}
function understory(name,rows) {
  const mushroom=name.startsWith('mushroom_')
  sprite(name,rows,palette,'fghim',y=>{
    if(y===15) return root
    if(y>=13) return collar
    if(!mushroom && y>=8) return leaf
    return null
  })
}
const gallery = new Map()
function sprite(name,rows,colors=palette,glow='fghim',rowColors=null){
  if(rows.length!==16)throw Error(name+' height '+rows.length)
  const grid=rows.flatMap((row,y)=>{
    if(row.length!==16)throw Error(name+' row '+y+': '+row)
    return [...row].map(c=>{
      if(c!=='.' && colors[c]==null)throw Error(name+' unknown colour '+c)
      return c
    })
  })
  const frame=grid.map((c,i)=>rowColors?.(i>>4)?.[c]??colors[c]??null)
  const mask=grid.map((c,i)=>glow.includes(c)?frame[i]:null)
  if(glow && !mask.some(Boolean))throw Error('Empty light layer '+name)
  gallery.set(name,frame)
  for(const lit of glow?[false,true]:[false]){
    const data=lit?mask:frame
    png(out+'fluorescent_'+name+(lit?'_lit':'')+'.png',16,16,(x,y)=>data[x+y*16])
  }
}

// Three mushroom growth habits. Each group has its own silhouette and light direction.
// A lime bell with a luminous underside, a leaning pair, then a brood of ink caps.
understory('mushroom_0',[
  '................',
  '................',
  '......cddc......',
  '....cdfggedb....',
  '...bdghffedcb...',
  '...cggeedcdca...',
  '..becddghgbcda..',
  '..dcbbdeecbaea..',
  '.bcaaabbabbbdb..',
  '..efggeffgffe...',
  '....bkwxlkb.....',
  '......uvwt......',
  '......vwva......',
  '.....twwut..k...',
  '...k.uxwvtdb....',
  '..abdvwwvkca....'
])
understory('mushroom_1',[
  '................',
  '................',
  '................',
  '.........cee....',
  '........dgfgd...',
  '.......dfhecda..',
  '......cedddbdcb.',
  '.....bcdbcaaadc.',
  '...dd.aabccdefb.',
  '..eghd.effglb...',
  '.dfdecd..wu.....',
  'bcbbbad.tvut....',
  '.efgfe..vxwt..d.',
  '...uvt..vwvb.cb.',
  '..bvwu.twwvkd...',
  '.bdvwvcbvwvub...'
])
understory('mushroom_2',[
  '................',
  '................',
  '................',
  '................',
  '.....cde........',
  '....dfhfd.......',
  '....egdcca......',
  '...bcdbbda..de..',
  '...babccdb.dfge.',
  '..d.efgfe.ceedc.',
  '.dfg.uwt..baacd.',
  'cegdd.vu...egf..',
  'babad.vwb..wu...',
  '.eff..vwu.tvb.d.',
  '..uwtbvxubwvbc..',
  '.acvkcvwvcvda...'
])

// Night orchids. Thin, asymmetric stems, open silhouettes, occasional pearly buds.
understory('flower_0',[
  '................',
  '................',
  '.......gf.......',
  '......ghf...g...',
  '...ge.fge.efg...',
  '...hfede.dhg....',
  '...egecddfe.....',
  '.....dcgcccffg..',
  '...gffehcddge...',
  '..efedeedc..mk..',
  '.....f.b...lk...',
  '......ak..jb....',
  '..lk..bj.jc.....',
  '...jkj.cbk..dd..',
  '....bbcbkcddc...',
  '......abbbb.....'
])
understory('flower_1',[
  '................',
  '..........ff....',
  '....gf...ghf....',
  '....hfe..fgd....',
  '....eed.ded..g..',
  '.gf..dccc..efg..',
  '.fged.cb.cefe...',
  '...edcbbcd......',
  '......kc...lg...',
  '...m...j..ll....',
  '...lk..bk.j..e..',
  '....jb.ack..ed..',
  '.....kj.b.cdc...',
  '..ed..bbkcba....',
  '...cccdcb..jk...',
  '.....ababbba....'
])
understory('flower_2',[
  '................',
  '................',
  '.....g...ef.....',
  '..eg.gf.fhe.....',
  '..hfefeefd...eg.',
  '...edbcd..fcfgf.',
  '....efge.ghde...',
  '...ef.dd..cdeef.',
  '.....kc..jb..e..',
  '......j.jk......',
  '..lk..bjb..m....',
  '...lj..c..lk....',
  '....jk.b..j..d..',
  '...d.bkcbk.cd...',
  '....dcbbccdc....',
  '......aabb......'
])
// Upright, arching and low tufts. Blade tips use ordinary albedo only.
// Keep the base in the same palette as the underlying mycelium.
const blades = {...turf, g:0x59872e,h:0x689b32,i:0x84b23b,j:0x9cc646,
  k:0x406b2f,l:0x395527,m:0x669141}
function grass(name,rows) {
  sprite(name,[...Array(16-rows.length).fill('................'),...rows],blades,'')
}
grass('sprout',[
  '.......i........',
  '....h..h....ji..',
  '.i..ig.h..h.h...',
  '.h..hf.g..g.g..i',
  '.gh.gh.f.gg.f.ih',
  '..g.fh.k.fi.f.g.',
  'i.f.eg.kgghkeh.g',
  '.hh.dkgefggkggge',
  '..fkceheffekfgk.',
  '..ekde.dkeflded.',
  '.d.abdc.kcdb.cb.'
])
grass('sprout_1',[
  '..........ji....',
  '......hi.ih.....',
  '.....hg..g...ij.',
  '..i..g..gf..ih..',
  '..hh.f..f..hg..h',
  'h..g.e.hf.ig..hg',
  '.hfgee.gf.g..hf.',
  '..kegfhgkffghf..',
  '.egddffkfegfkkc.',
  '..ekceekdfekdb..',
  '..cd.dcckc.ca...'
])
grass('sprout_2',[
  '.....h..........',
  '..i..ih..i...h..',
  '..h..hg..gh.ih..',
  'h.gf.fk.h.g.hg.h',
  '.hfgigk.gmg.gfih',
  '..gkhfggfgkhffg.',
  'h.fkfgkghegffegh',
  '.fgkefkeffkdfge.',
  '..flddekekcfdcd.',
  '.cd.ccb.cabd.cb.'
])

// Same attachment points at the upper and lower boundary.
sprite('vines',[
  '.......jb.......',
  '.......ca.......',
  '.....edcb.......',
  '....dc.bj.......',
  '....c..ajb......',
  '........kjce....',
  '........bc.dc...',
  '.......bca..b...',
  '.....kjkb.......',
  '....lj.cb.......',
  '....b..bca......',
  '........cj......',
  '........bded....',
  '.......akb.ec...',
  '.......cj.......',
  '.......jb.......'
],palette,'')
sprite('tip',[
  '.......jb.......',
  '.......cj..l....',
  '....ek.bj.lk....',
  '....cd.ccjb.....',
  '.....bccb.......',
  '.......jk.......',
  '......dcbc......',
  '.....edeede.....',
  '.....cgelgc.....',
  '.....efhhfe.....',
  '......fggf......',
  '.......ff.......',
  '.......e........',
  '................',
  '......g.........',
  '................'
])

const mat = [
  'cbccddcbccbddccb',
  'bcdddcbbdcccbbbc',
  'bccbacbdddbccdcd',
  'dcbabccdedbcdedd',
  'edbccddccbbddcce',
  'ddccedcbabcddbcc',
  'cccddcbbbcdecbab',
  'bcdccbdcddeccbcb',
  'bcbbbcdeccbbbcdc',
  'dcbbcdedcbccbddd',
  'cdcdecbbbcddccbc',
  'bcdccabccdeedcbb',
  'ccbbbcdeddccbcdd',
  'dcacdddcbabcddde',
  'dcbceccbcbcedcbd',
  'bcccbbccdddcbbcc'
]
function patch(rows,x,y,lines) {
  lines.forEach((line,j)=>[...line].forEach((v,i)=>{
    if(v==='.')return
    const row=(y+j)&15,col=(x+i)&15,s=rows[row]
    rows[row]=s.slice(0,col)+v+s.slice(col+1)
  }))
}
function shift(tile,dx,dy) {
  return tile.map((_,j)=>{
    const row=tile[(j+dy)&15]
    return row.slice(dx)+row.slice(0,dx)
  })
}
const mats=[mat,shift(mat,7,10),shift(mat,12,4),shift(mat,2,8)]
patch(mats[0],3,3,['ddc','de','ecb'])
patch(mats[0],9,9,['dbbd','cded','bcd'])
patch(mats[1],8,2,['ccbb','addc','bcfe','bdd'])
patch(mats[1],1,10,['ceec','dccb','bba'])
patch(mats[2],4,7,['bbcd','cdef','ddcc','ecb'])
patch(mats[2],11,0,['dbb','dcc','bbc'])
patch(mats[3],8,1,['cbbc','decd','efde','ccb'])
patch(mats[3],1,8,['cde','bdcc','aabc','bddc'])
for(const [i,rows] of mats.entries())sprite('mycelium_'+i,rows,turf,'')

// Keep the hanging fringe over vanilla dirt.
const bed={
  a:0x183530,b:0x1d4335,c:0x2b5439,d:0x376641,e:0x457943,
  f:0x579143,g:0x72aa3d
}
sprite('fringe',[
  'cdceeddeeedcdddc',
  'eedgfdeeefeddeee',
  'gfeedffedcddfgfe',
  'deeeddcdeeffddde',
  'bddcbbacgdeecbbc',
  'aaca...bfacc..ab',
  '..b....be.ab...a',
  '..a.....c..b....',
  '........a.......',
  '................',
  '................',
  '................',
  '................',
  '................',
  '................',
  '................'
],bed,'')

// Fibrous ivory columns, with broken shadows and small green points of attachment.
const fiber={
  a:0x4a7060,b:0x658b79,c:0x7f9f86,d:0x8eae8b,e:0xa3bc93,f:0xbacc9f,g:0xcee0b0,h:0xe5ebc1
}
sprite('mushroom_stem',[
  'cdeedeccdeedcded',
  'cdeeddccdeedcded',
  'ddefddcbdeedcddc',
  'ddefedbcdffecddc',
  'cdeeedbcdeffdddc',
  'cdeedeccdeffeddd',
  'cdeedfdddeeedddd',
  'cdeedfeddeeddded',
  'ccdedfeedeeccded',
  'ccdedfeeeedccdfd',
  'cbdeefedcedccefd',
  'ccdeeeeccedccefd',
  'dcddeedcceddeeed',
  'dcdedeccdeedeeed',
  'cdeedeccdeeeeded',
  'cdeedeccdeedcded'
],fiber,'')
sprite('flesh',[
  'eeefffggfffgeeee',
  'effggfffeffgffef',
  'ffghgfeeddefffff',
  'ffggfeeddddeffgg',
  'feffeeefffeedffg',
  'eeeffggggffeedef',
  'defgggffghgfeedf',
  'defffeedffgfeedf',
  'eeffeddddefgfedf',
  'fffeedddeefgfeef',
  'fgfefeeeffffefff',
  'ffffgggfffeddefg',
  'eeeefggfeddeeefg',
  'eeddeeeedddefffe',
  'feeeeeeeefffffed',
  'eeefffffgggffeee'
],fiber,'')

// Rounded plaques of living green; reserve the hottest tones for the spore eyes.
const skin={
  a:0x195038,b:0x1c683c,c:0x29843c,d:0x43983c,e:0x56ac32,f:0x72c22a,
  g:0x90d622,h:0xb2ef2b,i:0xd9ff4f,j:0xf6ffae,k:0xc4f734
}
const dome=[
  'deeeeeddcddddeed',
  'eeeeedcccddeeeee',
  'eeeddccdeeeeeeff',
  'eddccdeeffffeffe',
  'ddbcdefffefeeeed',
  'dccdeffeedddcccd',
  'cddefeeedcccbccc',
  'cdeeeedcccccddcc',
  'deeddcccddeeeedd',
  'eedcccdeeeffffee',
  'eedcbceeffggfffe',
  'eedcccdefgffeede',
  'feeddcdeeffeddce',
  'fffeedcddeedccde',
  'eefeedcccccbccde',
  'deeeeeddcccddddd'
]
const caps=[dome,shift(dome,6,9),shift(dome,12,3)]
patch(caps[0],1,1,['..dffd..','.egihgc.','dfijjhg.','egijihfb','dfhiigdc','.cfgfcb.','..cdc...'])
patch(caps[0],10,9,['.fg.','fhig','fihf','defc'])
patch(caps[1],9,3,['..eff.','.eghhf','efijig','fhiihf','fgghfc','cedec.'])
patch(caps[1],4,8,['.fg.','fhkf','egfd','cdc.'])
patch(caps[2],1,10,['.deef.','efhkgd','fhiigc','dfgged','.ddd..'])
patch(caps[2],8,2,['.fg','ghg','ghf'])
for(const [i,rows] of caps.entries())sprite('cap_'+i,rows,skin,'ijk')

// Fan the ribs and break the reflection into alternating long and short sections.
// The ribs meet on rows 0 and 15 so neighboring cells can share a direction.
const ribs={
  a:0x285f41,b:0x398452,c:0x519c49,d:0x77b744,e:0x92d944,
  f:0xb5ed4a,g:0xd0ff6a,h:0xe8ffac
}
sprite('gills',[
  'bedbcefacdebcdfc',
  'bdcbdfgbcddbbdec',
  'bdcbdfgbddcbbdfc',
  'bdccefgcddcacdfc',
  'cdccfgfddcbbdeec',
  'ceddefedcbbcefdc',
  'dfedefdcbacdfgcb',
  'dfeeeddcbacdgfbb',
  'defedccbadcegebb',
  'dfeecbbabdeffcbb',
  'cfedbaccbdeedbbd',
  'cfdbabdecdedcbce',
  'cfdbbcedbdecbbce',
  'cecbcedbcddccdde',
  'cedbceebcddbcdec',
  'bedbcefacdebcdfc'
],ribs,'g')

// The rim replaces side faces only when there are gills underneath.
// Keep the outside two columns at the same height between variants.
sprite('rim_0',[
  'eeeddccdeeefffee',
  'ffedcccdefffeeff',
  'eeedddddeeefdeee',
  'ddddefeedddccddd',
  'cddefggfeddcccdd',
  'ccdfghhgfdcccbbc',
  'cbcdghgfdccbccbc',
  'cbccdedccbbbcddc',
  'dbbccccbbbccdded',
  'cbbbbaabbcbccdcc',
  'baaabbbccbbbbaab',
  'edbbccccdccbbade',
  'hgdddeeffeddddfg',
  'khgfgghhihgfgghk',
  'ggkkihggggkkihgg',
  'ddefgeddddeffedd'
],skin,'kih')
sprite('rim_1',[
  'eeffedddccddeeee',
  'feeeeedccdddeeff',
  'edddedccbceefffe',
  'ddccdccbcdeffeee',
  'dcccdedbcddfdcdd',
  'cccdfgfcbdcccbcc',
  'cbbdefdcbbcddcdc',
  'cbbcccbbbcdefedc',
  'dcbbbaaabbcdeedd',
  'cdccbbbbabbcddcc',
  'bbccceecbbaabbbb',
  'edbddffdcaabbcde',
  'hgddeghgfdcccefg',
  'khgghhikhgeddghk',
  'ggkhgggghhkkihgg',
  'ddfeddddefgggfdd'
],skin,'kih')

sprite('stem_1',[
  'cdeedeccdeedcded',
  'cdeedeccdeedcdec',
  'cdeedeccdeedcddc',
  'cdeeedbcdedccdec',
  'cdfefebcddccdeec',
  'cdfefedcddccdeec',
  'cdfefgdcdddcdffc',
  'cdeefgedcddeeffd',
  'cdeeffedddeefeed',
  'cdeedeeedeeefedd',
  'cdeeccdeededefdd',
  'ddeedcdeddecefdd',
  'ddeedccddedcdeec',
  'cdeedeccdedccdec',
  'cdeedeccdeedcdec',
  'cdeedeccdeedcded'
],fiber,'')
sprite('gills_1',[
  'bedbcefacdebcdfc',
  'cecbbdfabcecbdec',
  'cfdcbefbccdccdec',
  'bdfcbdfbccdbdeec',
  'befcaceccccbdfec',
  'befdaaccbbcbefcb',
  'cbfebabcdcbcdgfc',
  'cceffcacdeecdgfd',
  'ddbefdbbceeedffd',
  'cdcbefdcacdedfec',
  'bdbbdefcabcdeedc',
  'beccdegbbcbbdfeb',
  'bedccfgcbcdccgfb',
  'bedbcefbcdedbffb',
  'becbcefbcdecbefc',
  'bedbcefacdebcdfc'
],ribs,'g')

const order=[
  'mycelium_0','mycelium_1','mycelium_2','mycelium_3','fringe','flesh',
  'mushroom_stem','stem_1','gills','gills_1','rim_0','rim_1',
  'cap_0','cap_1','cap_2','mushroom_0','mushroom_1','mushroom_2',
  'flower_0','flower_1','flower_2','sprout','sprout_1','sprout_2',
  'vines','tip'
]
const frames=order.map(n=>gallery.get(n)).filter(Boolean)
const size=160, gutter=12, tile=size+gutter
png(install?'docs/assets/fluorescent-flora.png':out+'sheet.png',tile*6+gutter,tile*Math.ceil(frames.length/6)+gutter,(x,y)=>{
  const row=Math.floor(y/tile)
  const count=Math.min(6,frames.length-row*6)
  const start=x-(6-count)*tile/2
  if(start<0 || start>=count*tile) return 0x0d161c
  const col=Math.floor(start/tile)
  const u=start%tile-gutter,v=y%tile-gutter
  return u<0 || v<0 ? 0x0d161c :
    frames[row*6+col]?.[Math.floor(v/10)*16+Math.floor(u/10)]??0x243439
})
