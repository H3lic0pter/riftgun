// Original 16x16 terrain art. Node 22+, preview by default. --install writes only these 19 sprites.
import { png } from './pixel-png.mjs'
const out = 'build/geology-art/'
const live = 'versions/1.21.1/src/main/resources/assets/riftgun/textures/block/'
const ramp = hex => hex.split(' ').map(s=>parseInt(s,16))
const slate = ramp('202929 2a3531 334038 3c463e 414941 485147 535b4e 606855')
const pumice = ramp('222d29 31382b 414934 4a523b 565d43 5e6448 686c4d 797c51 969252')
const sulfur = ramp('3d3d29 5c562c 776527 93802c b4982c caae32 e1c445 f5db64')
const sand = ramp('484838 555343 66624b 6f6b50 79745a 867f60 968c69 a99d75 bcae80')
const lime = ramp('23342b 364a32 465d38 59733e 668345 77954d 8da958 a7bc71')
const address = (x,y)=>(y&15)*16+(x&15)
function stamp(grid,palette,x,y,shape) {
  shape.split('/').forEach((row,j)=>[...row].forEach((v,i)=>{
    if(v!=='.')grid[address(x+i,y+j)]=palette[+v]
  }))
}
const ledges = ['....666../.556554../444322233/3322.....',
 '...655.../565433322/43222....', '....66/..5543/553222/322...', '...65/65543/4332.',
 '.5566/44333/322..','...56/.5543/3322.']
const pores = ['.11./1001/1223/.78.', '011/123/.76','11/23/76','01/76','1/7','12/65']
const seams = [
 [[-2,5,'...1233/..2456./.3543../233....'],[6,1,'....33./..3564./.47632./3652...'],[6,10,'....233/.235643/346532./232....'],[1,12,'34/5.'],[13,8,'56']],
 [[1,3,'....1344/..234563/.346753./26543.../33......'],[10,1,'33/5.'],[5,10,'..23/3465/232.'],[10,7,'..13/.363/452./3...'],[13,14,'242'],[0,12,'53']],
 [[2,1,'..32/345./43..'],[10,2,'.33/572'],[-1,8,'......23/...23463/.356654./46422.../32......'],[8,7,'344/52.'],[7,11,'...1245/..35663/36543../32.....']]
]
const veins = [
 [[2,3,'......7...../.....76...5./...6.65..65./..65.54.64../..5464353.../..343422..../233211......'],[11,12,'..6./.54./3421'],[12,5,'34/2.']],
 [[6,7,'.....7..../..6..66.7./..65.5546./..453454../.443232.../3321......'],[0,2,'...6./.7.5./.6543/4432.'],[6,5,'34'],[2,12,'4/3']],
 [[0,8,'....7..../...76.6../.6.6554../.555432../344321.../32.......'],[8,1,'....7./.6.76./.5454./35432./32....'],[11,9,'45/3.'],[5,5,'34']]
]
const pits = [
 [[2,3,0],[7,2,4],[1,8,3],[5,11,2],[10,8,1],[14,5,5],[12,13,4],[8,10,4]],
 [[2,8,1],[1,4,5],[7,6,4],[9,10,0],[6,13,4],[11,2,3],[13,7,2],[5,1,5]],
 [[4,4,1],[2,6,4],[8,2,2],[11,9,1],[13,3,4],[5,11,3],[1,13,4],[8,8,5]],
 [[1,10,0],[6,8,3],[10,4,1],[8,12,4],[13,11,3],[2,3,2],[6,3,5],[12,1,4]]
]
function paint(kind,variant) {
  let seed=0x13ab873+4273*variant+547*kind
  const rand=n=>Math.floor(((seed=(Math.imul(seed,1664525)+1013904223)>>>0)/4294967296)*n)
  const gravel=kind===4, porous=kind===1||kind===2
  const p=gravel?sand:porous?pumice:slate
  const cells=Array(256).fill(p[4])
  // Underpainting wraps at block boundaries. Use two scales of interlocking chips.
  for(let i=0;i<92;i++){
    const x=rand(16),y=rand(16),c=[2,3,3,4,4,5,5,6][rand(8)]
    const len=i<55?2+rand(gravel?2:4):1
    for(let j=0;j<len;j++) {
      cells[address(x+j,y)] = p[c]
      if(rand(3)===0)cells[address(x+j,y+1)] = p[c]
    }
  }
  if(gravel){
    const chips=['.76/542/21.','86/21','65/12','67/3.','6/1','5/2','8/2','32']
    for(let i=0;i<22;i++)stamp(cells,sand,rand(16),rand(16),chips[Math.min(7,Math.floor(i/3))])
  }else{
    for(let i=0;i<5;i++)stamp(cells,p,rand(16),3*i+rand(2),ledges[rand(ledges.length)])
    if(porous){
      for(const [x,y,j] of pits[variant].slice(0,kind===1?8:4))stamp(cells,pumice,x,y,pores[j])
    }else{
      for(let i=0;i<2;i++)stamp(cells,p,rand(16),rand(16),i?'.32/22./1..':'...22/.223./13...')
    }
    if(kind===2)for(const s of seams[variant])stamp(cells,sulfur,...s)
    if(kind===3)for(const [x,y,form] of veins[variant]){
      // Carve a narrow socket, then draw the lime facets.
      stamp(cells,lime,x,y+1,form.replace(/[0-9]/g,'0'))
      stamp(cells,lime,x,y,form)
    }
  }
  return cells
}
const families=['etchstone','porous_etchstone','sulfur_rock','crystalline_etchstone','acid_gravel']
const tiles=families.map((name,k)=>Array.from({length:k===1?4:3},(_,v)=>{
  const art=paint(k,v)
  for(const lit of k===3?[false,true]:[false]){
    const file=name+'_'+v+(lit?'_lit':'')+'.png'
    const color=(x,y)=>{
      const c=art[address(x,y)]
      return !lit||lime.indexOf(c)>=4?c:null
    }
    png(out+file,16,16,color)
    if(process.argv.includes('--install'))png(live+file,16,16,color)
  }
  return art
}))
// One enlarged sample of every tile, then a 7x2 wall for assessing repetition.
const bg=0x10191a
png(out+'tiles.png',1032,760,(x,y)=>{
  const k=Math.floor(y/152),v=y%152-12
  if(v<0||v>=128)return bg
  if(x<560){
    const u=x%140-8
    return u<0||u>=128?bg:tiles[k][Math.floor(x/140)]?.[address(u>>3,v>>3)]??bg
  }
  const u=x-570
  if(u<0||u>=448)return bg
  const b=tiles[k],j=Math.floor(u/64)
  return b[(j+Math.floor(v/64)*2+Math.floor(j/4))%b.length][address(u>>2,v>>2)]
})
const map=['000000000000004444','000000000004444444','000011100044444411','011111111444111110','111221111111111000','112221111113330000','111111100033000000','001110000000003000']
png(out+'mix.png',1152,512,(x,y)=>{
  const i=x>>6,j=y>>6,b=tiles[+map[j][i]]
  return b[(i*31+j*7+((i*j+3*j)%7))%b.length][address(x>>2,y>>2)]
})
