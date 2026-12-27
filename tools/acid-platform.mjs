// Original 16px sprites, models, state tables and drops for the extraction platform.
// Run from the repository root with Node 22+. Shared art and loot tables.
import { png } from './pixel-png.mjs'
import { mkdirSync,writeFileSync } from 'node:fs'
import { dirname } from 'node:path'
const art='src/adventure/platform/assets/riftgun/'
const data='src/main/resources/data/riftgun/'
function json(path, obj) {
  mkdirSync(dirname(path),{recursive:true})
  const content = JSON.stringify(obj,null,2)+'\n'
  writeFileSync(path,content)
  // Copper chains introduced a new ID for the original iron chain.
  if(path.startsWith(data) && content.includes('"minecraft:chain"')) {
    const modern='versions/26.1.2/'+path
    mkdirSync(dirname(modern),{recursive:true})
    writeFileSync(modern,content.replaceAll('"minecraft:chain"', '"minecraft:iron_chain"'))
  }
}
function sprite(name,pixel,frames) {
  const path=art+'textures/block/'+name+'.png'
  png(path,16,frames?32:16,(x,y)=>pixel(x,y%16,y>=16))
  if(frames)json(path+'.mcmeta',{animation:{frames:frames.map(([index,time])=>({index,time}))}})
}
const steel='steel_plate',rust='rusted_steel_plate',warn='caution_plate',grate='industrial_grate',
  lamp='industrial_lamp',beacon='warning_beacon'
const signs=['corrosion_sign']
const ink=0x171e23
const point=(x,y)=>(x*6871+y*1337+x*y*9391+199)%97
function shade(c,b) {
  const v=k=>Math.max(0,Math.min(255,((c>>k)&255)+b))
  return v(16)*65536+v(8)*256+v(0)
}
function plate(x,y,base=0x495155,oxidized=false) {
  const e=Math.min(x,y,15-x,15-y),n=point(x,y)
  const a=Math.min(x,15-x), b=Math.min(y,15-y)
  if(e===0)return x===0||y===0?0x636969:0x242b2c
  if(a>=2&&a<=3&&b>=2&&b<=3)return a===2&&b===2?0xabb1a6:a===3&&b===3?ink:0x363b39
  const rustSpot=oxidized&&(e<2+n%3||((x-4)**2+(y-10)**2<10+n%9)||x===12&&y<9)
  if(rustSpot)return [0x733f29,0x523427,0x934f2d,0x673d2b,0xb66734][n%5]
  if(y===1||x===1)return shade(base,-10)
  return shade(base,(n%9)-4+(y<5?4:0)+(n===3?17:0))
}
sprite(steel,(x,y)=>plate(x,y))
sprite(rust,(x,y)=>plate(x,y,0x514b42,true))
sprite(warn,(x,y)=> y<2||y>13?plate(x,y,0x303536):
  shade((x+y)%8<4?0xe7a630:0x282929,point(x,y)%14-8+(y===2?29:y===13?-25:0)))
sprite(grate,(x,y)=>Math.min(x,y,15-x,15-y)===0?plate(x,y):
  x%4===1?0x7c8480:x%4===0?0x383e41:y%4===2?0x585c59:y%4===3?0x23282c:null)
sprite('lamp_guard',(x,y)=>shade(0x323135,point(x,y)%12+(y===1?29:0)))
function lens(name,red,frames) {
  sprite(name,(x,y,dim)=>{
    if(dim||name==='lamp_out')return shade(red?0xba2023:0x574431,point(x,y)%13)
    const r=Math.min(x,y,15-x,15-y)
    return (red?[0xa61921,0xef2225,0xff4242,0xffb08b]:[0xc65e1b,0xff9834,0xffcf62,0xffefb0])[Math.min(3,r>>1)]
  },frames)
}
lens('lamp_out',false)
lens('lamp_warm',false)
lens('lamp_flicker',false,[[0,59],[1,2],[0,3],[1,4],[0,83],[1,1],[0,3],[1,2]])
lens('beacon_flash',true,[[0,20],[1,20]])
sprite('beacon_dim',(x,y)=>shade(0x681b22,point(x,y)%13))
// Three blades around a clear central hub. Keep the original registry ID for existing signs.
const trefoil=[
  '....#......#....',
  '...###....###...',
  '...###....###...',
  '..#####..#####..',
  '..####....####..',
  '.......##.......',
  '.......##.......',
  '................',
  '.......##.......',
  '......####......',
  '.....######.....',
  '......####......'
]
sprite('corrosion_sign',(x,y)=>{
  const edge=Math.min(x,y,15-x,15-y)
  if(!edge)return [0x613c23,0x322a23,0x49342b,0x27241f][point(x,y)%4]
  if(trefoil[y-2]?.[x]==='#')return 0x161918
  return shade(edge===1?0xb87d1d:0xd99a21,point(x,y)%15-7)
})

// Models face north. A lamp's back plate rests against the south edge of its cell.
const ref=name=>'riftgun:block/'+name
const directions=['north','east','south','west','up','down']
function orient(d){
  const i=directions.indexOf(d)
  return i<4?{y:90*i}:{x:i===4?270:90}
}
const model=(name,props)=>json(art+'models/block/'+name+'.json',props)
const states=(name,props)=>json(art+'blockstates/'+name+'.json',props)
const part=(name,d='north')=>({model:ref(name),...orient(d)})
const item=(id,name=id)=>json(art+'models/item/'+id+'.json',{parent:ref(name)})
const cube=(from,to,key,lit=false,stretch=false)=>({
  from,to,...(lit?{shade:false,neoforge_data:{block_light:15,sky_light:15,ambient_occlusion:false}}:{}),
  faces:Object.fromEntries(directions.map(d=>[d,{texture:'#'+key,...(stretch?{uv:[0,0,16,16]}:{})}]))
})
function mesh(name,textures,elements){
  model(name,{parent:'minecraft:block/block',render_type:'minecraft:cutout_mipped',
    textures:{particle:ref(Object.values(textures)[0]),...Object.fromEntries(Object.entries(textures).map(([k,v])=>[k,ref(v)]))},elements})
}
for(const b of [steel,rust,warn]){
  model(b,{parent:'minecraft:block/cube_all',textures:{all:ref(b)}})
  states(b,{variants:{'':part(b)}})
  item(b)
}
for(const [suffix,y] of [['_top',13],['_bottom',0]])
  mesh(grate+suffix,{mesh:grate,edge:steel},[cube([0,y,0],[16,y+3,16],'mesh')])
states(grate,{variants:{'half=bottom':part(grate+'_bottom'),'half=top':part(grate+'_top')}})
item(grate,grate+'_bottom')
for(const b of [lamp,beacon]){
  const signal=b===beacon
  for(const type of ['lit','out',...signal?[]:['fault']]){
    const tex=signal?(type==='out'?'beacon_dim':'beacon_flash'):
      type==='out'?'lamp_out':type==='fault'?'lamp_flicker':'lamp_warm'
    const elements=[
      cube([2,2,13],[14,14,16],'steel'),
      cube([3,3,5],[13,13,13],'glass',type!=='out',true)]
    // Open cage. The lens must remain visible from the side at sea level.
    for(const x of [2,13])for(const y of [2,13])
      elements.push(cube([x,y,4],[x+1,y+1,13],'guard'))
    for(const y of [2,13])elements.push(cube([3,y,4],[13,y+1,5],'guard'))
    for(const x of signal?[2,13]:[2,6,9,13])elements.push(cube([x,3,4],[x+1,13,5],'guard'))
    mesh(b+'_'+type,{steel,glass:tex,guard:'lamp_guard'},elements)
  }
  const variants={}
  for(const facing of directions)for(const power of [true,false])for(const wear of [0,1,2]){
    const suffix=power||wear===1?'out':wear===2&&!signal?'fault':'lit'
    variants['facing='+facing+',powered='+power+',wear='+wear]=part(b+'_'+suffix,facing)
  }
  states(b,{variants})
  item(b,b+'_lit')
}
for(const name of signs){
  // Viewed from north, east is the left edge. Wrap each outer pixel strip over the rim.
  mesh(name,{sign:name,back:steel},[{
    from:[0,0,15],to:[16,16,16],
    faces:{
      north:{texture:'#sign',uv:[0,0,16,16]},
      east:{texture:'#sign',uv:[0,0,1,16]},
      south:{texture:'#back',uv:[0,0,16,16]},
      west:{texture:'#sign',uv:[15,0,16,16]},
      up:{texture:'#sign',uv:[16,0,0,1]},
      down:{texture:'#sign',uv:[16,15,0,16]}
    }
  }])
  states(name,{variants:Object.fromEntries(directions.slice(0,4).map(d=>['facing='+d,part(name,d)]))})
  json(art+'models/item/'+name+'.json',{parent:'minecraft:item/generated',textures:{layer0:ref(name)}})
}
for(const b of [steel,rust,warn,grate,lamp,beacon,...signs]){
  json(data+'loot_table/blocks/'+b+'.json',{type:'minecraft:block',pools:[
    {rolls:1,conditions:[{condition:'minecraft:survives_explosion'}],entries:[{type:'minecraft:item',name:'riftgun:'+b}]}
  ]})
}
// Separate pools keep the workshop, bunkroom and sample lab distinct.
const stock={
  workshop:['iron_ingot','copper_ingot','redstone','iron_pickaxe','shears'],
  stores:['bucket','chain','iron_nugget','copper_ingot','coal'],
  maintenance:['copper_ingot','redstone','iron_ingot','iron_axe','chain'],
  lab:['glass_bottle','riftgun:acid_bucket','potion','potion','glass_bottle'],
  quarters:['bread','cooked_cod','potion','milk_bucket','baked_potato'],
  control:['paper','paper','compass','spyglass','redstone']
}
function entry(id){
  const item={type:'minecraft:item',name:id.includes(':')?id:'minecraft:'+id}
  if(id==='potion')item.functions=[{function:'minecraft:set_potion',id:'minecraft:water_breathing'}]
  return item
}
// One shared weighted pool for single containers and complementary double-chest budgets.
const supplies = [
  [12, ['iron_nugget','copper_ingot','coal','stick','paper','glass_bottle','rotten_flesh']],
  [6, ['iron_ingot','redstone','chain','bucket']],
  [2, ['iron_pickaxe','iron_axe','shears','bread','baked_potato']],
  [1, ['potion','riftgun:acid_bucket','spyglass']]
].flatMap(([weight,items])=>items.map(id=>({...entry(id),weight})))
const storagePath=data+'loot_table/chests/acid_platform/storage'
json(storagePath+'_item.json',{type:'minecraft:chest',pools:[{rolls:1,entries:supplies}]})
for(let n=0;n<=6;n++){
  const rolls=n||{type:'minecraft:uniform',min:3,max:7}
  json(storagePath+(n?'_'+n:'')+'.json',{type:'minecraft:chest',pools:[
    {rolls,entries:[{type:'minecraft:loot_table',value:'riftgun:chests/acid_platform/storage_item'}]}
  ]})
}
for(const [room,contents] of Object.entries(stock))
  json(data+'loot_table/chests/acid_platform/'+room+'.json',{type:'minecraft:chest',pools:[
    {rolls:{type:'minecraft:uniform',min:2,max:4},entries:contents.map(entry)},
    ...(room==='control'?[{rolls:1,conditions:[{condition:'minecraft:random_chance',chance:0.3}],
      entries:[{...entry('map'),functions:[{function:'riftgun:labyrinth_map'}]}]}]:[])
  ]})
