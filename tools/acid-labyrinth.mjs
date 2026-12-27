// Original procedural pixel art and sparse room templates for the Corrosive Sea.
import { png } from './pixel-png.mjs'
import fs from 'node:fs'
import z from 'node:zlib'
import {dirname} from 'node:path'
const root='src/main/resources/',art='src/adventure/labyrinth/assets/riftgun/',data=root+'data/riftgun/'
function write(f,b){fs.mkdirSync(dirname(f),{recursive:true});fs.writeFileSync(f,b)}
function json(f,v){write(f+'.json',JSON.stringify(v,null,2)+'\n')}
const id=s=>'riftgun:'+s,brick='abyssal_bricks',tile='abyssal_tiles',carve='chiseled_abyssal_bricks',lamp='luminous_abyssal_bricks',nest='infested_abyssal_bricks'
const blocks=[brick,tile,carve,lamp,nest]
const noise=(x,y)=>((Math.imul(7831*x+12131*y+21,187917173)>>>9)%23)
const rock=[0x182b29,0x233834,0x293f3b,0x304743,0x364f49,0x3e5850,0x547463,0x75947a]
const motif=[
 '0000000000000000','0111111111111110','0100000110000010','0101110110111010',
 '0101000110001010','0101011111101010','0000010110100000','0111111001111110',
 '0111111001111110','0000010110100000','0101011111101010','0101000110001010',
 '0101110110111010','0100000110000010','0111111111111110','0000000000000000']
for(const b of blocks){
 const tex=b===nest?brick:b
 if(b!==nest)png(art+'textures/block/'+b+'.png',16,16,(x,y)=>{
   const n=noise(x,y),k=n<3?-1:n>18?1:0
   if(b===brick||b===tile){
     const h=b===brick?8:16,w=b===brick?((y<8)?10:8):16
     const u=(x+(y<8?0:4)*(b===brick?1:0))%w,v=y%h
     if(v===h-1||u===w-1||x===15&&y<8)return rock[n<4?1:0]
     if(!v||!u)return rock[n<5?3:5]
     if(b===tile && Math.min(u,v,14-u,14-v)===2)return rock[n<16?2:3]
     return rock[3+k+(v===h-2||u===w-2?-1:noise(x>>2,y>>1)>17?1:0)]
   }
   if(b===lamp){
     const d=Math.abs(2*x-15)+Math.abs(2*y-15)
     if(d<7)return n<16?0xb6f542:0xe0ff85
     if(d===12||d===14)return d===12?0x83ff30:0x628838
   }
   if(motif[y][x]==='1')return rock[6+k]
   return rock[(y>0&&motif[y-1][x]==='1'?1:2)+k]
 })
 json(art+'blockstates/'+b,{variants:{'':{model:id('block/'+b)}}})
 json(art+'models/block/'+b,{parent:'minecraft:block/cube_all',textures:{all:id('block/'+tex)}})
 json(art+'models/item/'+b,{parent:id('block/'+b)})
 const conditions=[{condition:'minecraft:survives_explosion'}]
 if(b===nest)conditions.push({condition:'minecraft:match_tool',predicate:{predicates:{'minecraft:enchantments':[{enchantments:'minecraft:silk_touch',levels:{min:1}}]}}})
 json(data+'loot_table/blocks/'+b,{type:'minecraft:block',pools:[{rolls:1,conditions,entries:[{type:'minecraft:item',name:id(b===nest?brick:b)}]}]})
}
json(root+'data/minecraft/tags/block/needs_diamond_tool',{replace:false,values:blocks.map(id)})
json('versions/1.21.1/'+root+'assets/riftgun/models/item/acid_silverfish_spawn_egg',{parent:'minecraft:item/template_spawn_egg'})
const eyes=(x,y)=>y===2&&(x===2||x===4)
// The outer model layers are fins. Keep the space between individual spines transparent.
png(art+'textures/entity/acid_silverfish.png',64,32,(x,y)=>{
  if(eyes(x,y))return 0xdaff52
  if(x<20)return (y===9||y===10)&&x%4<2?0x89bf39:rock[noise(x,y)%4+(y%5===1?2:1)]
  const [u,v,w,h,d]=y<11?[x-20,y,10,8,3]:y<18?[x-20,y-11,6,4,3]:[x-20,y-18,6,5,2]
  if(v<d||v>=h+d||u>=2*(w+d))return null
  const a=u%(w+d)-d,b=v-d
  if(a<0)return b===h-2?0x436049:null
  const edge=Math.min(a,w-a-1)
  const tooth=edge<2?h-2-edge:((a&1)===0?1:3)
  if(b<tooth)return null
  return b===tooth?0xb6f542:b===tooth+1?0x73943b:rock[noise(x,y)%3+2]
})
png(art+'textures/entity/acid_silverfish_eyes.png',64,32,(x,y)=>eyes(x,y)?0xcfff36:null)
png(art+'textures/map/decorations/acid_labyrinth.png',16,16,(x,y)=>{
 const r=Math.abs(x-7.5)+Math.abs(y-7.5)
 if(r>8)return null
 return r>6?0x122324:r===6||motif[y][x]==='1'?0xb6f542:0x254338
})
const ruin=id('acid_labyrinth')
json(data+'worldgen/structure/acid_labyrinth',{type:ruin,biomes:['corrosive_ocean','corrosive_sea'].map(id),step:'surface_structures',spawn_overrides:{}})
json(data+'worldgen/structure_set/acid_labyrinths',{structures:[{structure:ruin,weight:1}],placement:{type:'minecraft:random_spread',locate_offset:[8,0,8],spacing:160,separation:64,salt:86745103}})
json(data+'tags/worldgen/structure/on_labyrinth_maps',{values:[ruin]})
json(root+'data/minecraft/tags/worldgen/biome/water_on_map_outlines',{values:[id('corrosive_ocean')]})
const item=(name,weight,functions)=>({type:'minecraft:item',name:'minecraft:'+name,weight,functions})
const uniform=(min,max)=>({type:'minecraft:uniform',min,max})
const stack=(name,weight,min,max)=>item(name,weight,[{function:'minecraft:set_count',count:uniform(min,max)}])
const potion=kind=>item('potion',2,[{function:'minecraft:set_potion',id:'minecraft:long_'+kind}])
json(data+'loot_table/chests/acid_labyrinth_corridor',{type:'minecraft:chest',pools:[
 {rolls:uniform(4,8),entries:[
   stack('iron_ingot',16,3,8),stack('gold_ingot',12,2,5),stack('emerald',12,2,5),
   stack('lapis_lazuli',9,4,10),stack('cooked_beef',12,3,6),stack('arrow',11,8,16),
   stack('golden_carrot',7,2,5),stack('experience_bottle',8,3,8),stack('diamond',6,1,2),
   item('golden_apple',3),potion('water_breathing'),potion('night_vision')]}
]})
// Book levels are curated separately from the vanilla enchanting rolls on gear.
const books=[
 ['mending',1,2],['unbreaking',3],['efficiency',uniform(4,5)],['fortune',3],['silk_touch',1],
 ['sharpness',uniform(4,5)],['looting',3],['power',uniform(4,5)],['protection',4],['feather_falling',4],
 ['aqua_affinity',1,5],['respiration',3,5],['depth_strider',3,5]
]
const equipment=['sword','pickaxe','axe','shovel','helmet','chestplate','leggings','boots']
const enchants=['unbreaking','mending','vanishing_curse','binding_curse','efficiency','silk_touch','fortune',
 'sharpness','smite','bane_of_arthropods','looting','sweeping_edge','knockback','fire_aspect','protection',
 'fire_protection','blast_protection','projectile_protection','thorns','feather_falling','depth_strider',
 'frost_walker','respiration','aqua_affinity'].map(n=>'minecraft:'+n)
json(data+'loot_table/chests/acid_labyrinth',{type:'minecraft:chest',pools:[
 {rolls:uniform(4,7),entries:[
   stack('iron_ingot',24,3,7),stack('gold_ingot',21,2,5),stack('emerald',16,2,5),
   stack('experience_bottle',18,4,8),stack('lapis_lazuli',9,4,8),item('golden_apple',9),stack('golden_carrot',3,2,6)]},
 {rolls:1,entries:[stack('diamond',1,2,4)]},
 {rolls:uniform(1,2),entries:[
   ...equipment.map(part=>item('diamond_'+part,4,[
     {function:'minecraft:set_damage',damage:uniform(0.4,1)},
     {function:'minecraft:enchant_with_levels',levels:uniform(25,35),options:enchants}])),
   ...books.map(([name,level,weight=3])=>item('book',weight,[
     {function:'minecraft:set_enchantments',enchantments:{['minecraft:'+name]:level}}])),
   item('enchanted_golden_apple',8),stack('netherite_scrap',12,1,2)]}
]})

// Single-palette structure NBT. Rooms contain the interior only; the maze supplies the walls.
function room(name,width,height,decorate){
 const palette=[],blocks=[],ids=new Map()
 function put(x,y,z,b,nbt,Properties){
   const state={Name:b.includes(':')?b:id(b),Properties:Properties||{}}
   const key=JSON.stringify(state)
   if(!ids.has(key)){ids.set(key,palette.length);palette.push(state)}
   blocks.push({state:ids.get(key),pos:[x,y,z],...(nbt?{nbt}:{})})
 }
 decorate(put)
 const chunks=[],bytes=[0,1,2,4,8,4,8],names=['','Int8','Int16BE','Int32BE','BigInt64BE','FloatBE','DoubleBE']

function emitNum(t,n){const b=Buffer.alloc(bytes[t]);b['write'+names[t]](n);chunks.push(b)}
function str(s){const b=Buffer.from(s);emitNum(2,b.length);chunks.push(b)}
function type(v){return typeof v==='number'?3:typeof v==='string'?8:Array.isArray(v)?9:10}
function emit(v){
 switch(type(v)){
 case 3:return emitNum(3,v)
 case 8:return str(v)
 case 9:emitNum(1,v.length?type(v[0]):10);emitNum(3,v.length);for(const x of v)emit(x);return
 case 10:for(const [key,x] of Object.entries(v)){emitNum(1,type(x));str(key);emit(x)}emitNum(1,0)
 }
}

 emitNum(1,10);str('');emit({DataVersion:3955,size:[width,height,width],palette,blocks,entities:[],riftgun_anchor:[width>>1,0,width>>1]})
 write(data+'structure/labyrinth/'+name+'.nbt',z.gzipSync(Buffer.concat(chunks)))
}
function columns(p,n,h){
 for(const x of [2,n-3])for(const z of [2,n-3])for(let y=0;y<h;y++)
   p(x,y,z,y===h-2?lamp:y===0||y===h-1?carve:tile)
}
room('core',13,9,p=>{
 columns(p,13,9)
 for(let x=4;x<=8;x++)for(let z=5;z<=9;z++)p(x,0,z,(x+z)%2?tile:carve)
 for(let x=5;x<=7;x++)for(let y=1;y<=4;y++)p(x,y,8,x===6||y===4?lamp:carve)
 p(6,1,7,carve)
 p(6,2,7,'minecraft:structure_block',{id:'minecraft:structure_block',mode:'DATA',metadata:'core:north'},{mode:'data'})
})
room('treasure',8,4,p=>{
 for(let x=2;x<=5;x++)p(x,0,4,x===2||x===5?lamp:carve)
 p(4,1,4,'minecraft:chest',{id:'minecraft:chest',LootTable:id('chests/acid_labyrinth')},{facing:'north',type:'single',waterlogged:'false'})
})
room('pillars',8,4,p=>columns(p,8,4))
room('shaft',8,9,p=>columns(p,8,9))
room('shrine',8,4,p=>{
 for(let x=2;x<=5;x++)for(let z=2;z<=5;z++)p(x,0,z,x===z||x+z===7?lamp:tile)
 for(const x of [2,5])for(let y=1;y<4;y++)p(x,y,5,carve)
})
room('rubble',8,4,p=>{
 for(let x=1;x<7;x++)for(let z=1;z<7;z++)for(let y=0;y<noise(x,z)%3;y++)p(x,y,z,y?carve:brick)
})
room('nest',8,4,p=>{
 for(let x=1;x<7;x++)for(let z=1;z<7;z++)if(noise(x,z)%3===1)p(x,0,z,brick)
 p(3,3,3,lamp)
})
