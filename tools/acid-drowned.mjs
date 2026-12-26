// Original drowned UV atlas. Each strip wraps right, front, left, back.
import {png} from './pixel-png.mjs'
const root='versions/1.21.1/src/main/resources/assets/riftgun/textures/entity/acid_drowned'
const colors={
 x:0x0e140b,s:0x263217,d:0x405921,m:0x658632,h:0x88aa48,f:0xaac960,
 k:0x99835c,b:0xdec991,l:0x536932,a:0x829941,g:0x395f24,e:0x749d24,
 i:0x67930b,j:0x043f1b,
 q:0x191f19,w:0x2a372e,r:0x404e40,t:0x586a55,y:0x77886b,
 u:0x493923,c:0x775833,o:0xa17a43,p:0xcba661,v:0x354923,z:0x222e19
}
const base=[],outer=[],glow=[]
function stamp(map,x,y,rows){
 rows.forEach((row,j)=>[...row].forEach((c,i)=>{
   if(c==='.')return
   if(colors[c]==null)throw Error(c)
   map[x+i+64*(j+y)]=colors[c]
 }))
}
function cube(u,v,w,h,d,top,bottom,rows,layer=base){
 if(rows.length!==h)throw Error('height')
 for(const row of rows)if(row.replaceAll(' ','').length!==2*(w+d))throw Error(row)
 for(let j=0;j<d;j++){
    stamp(layer,u+d,v+j,[top.repeat(w)+bottom.repeat(w)])
 }
 stamp(layer,u,v+d,rows.map(s=>s.replaceAll(' ','')))
}
// Moss-green skin, split jaw and a shadowed brow.
cube(0,0,8,8,8,'m','s',[
 'dddmhhmm mhhffhhm mmmhhmmm mmmdmmdd',
 'ddmmhmmd hhfhmmhh hmhmmddd dmmmmmdd',
 'dddhmmdd mhmmhffh mmdmhmmm mmmhmmdd',
 'sddmddss dssmdssd ssdmmdmm dddhmmdd',
 'ssdddsxx xgeddegx xxsdmmds sddmmdds',
 'ddmdhhdm hdmssmdh mdhmmdds ddhmmdds',
 'dmdmmmds dsxxxxsd sddmmdsd mmmdddds',
 'ssdddssk mkbxxkbm kssddsss dddddsss'])
// Eyes are additive. A dim outer edge keeps the two lime pupils distinct in acid fog.
stamp(glow,9,12,['ji..ij'])
// Overhanging growth. Leave the eye line and lower jaw clear.
cube(0,0,8,8,8,'v','.',[
 'zvvlllvv vlllaall llvvvlvv vvvlllvl',
 'zzvvvlvv llvl..vv vvlvvvzz zlvvvlvv',
 'z..zvlvz lv....vl lvvz..zz .vvz.vvz',
 '...zvlz. v......v lvz...z. .vz..vz.',
 '....vv.. ........ vz...... .v...zz.',
 '....lv.. ........ v....... .....v..',
 '....l... ........ ........ ........',
 '........ ........ ........ ........'],outer)
stamp(outer,8,0,['vvlllvlv','vlaalvvl','vlllvvvl','zvvvvlal','vvlvvlll','llvlvvvl','lvvllvvv','vvlalllv'])
// Faded grey-green coat with exposed ribs and a weathered brass clasp.
cube(16,16,8,12,4,'r','q',[
 'rrrt ytrddrty trrr rytrrryt',
 'rwrr trwsswrt rwrr rttrrttr',
 'wrrt rwqmdqwr trrw rrrwwrrr',
 'wrrr wqhkksqw rrww rwwrrwwr',
 'wwwr wqsdmsqr rrrw wrwtrwrw',
 'rrrw wqbkksqr wrrr rrrtrrrr',
 'rwrr rwsssdwr rrwr rrwrrwrr',
 'wwrw rwdhhmwr wrww wwwwrrww',
 'uuuu uuucocuu uuuu ucuuuucu',
 'qqww wqqqqqqw wqqq wqqwwqqw',
 'wrww rrwqqwrr rrww rwrrwwrr',
 'wrqq rwqqqqwr wqwr wwrrqwrq'])
stamp(outer,20,20,['yt....ty','tyr..ryt','rto..otr','.ro..cwr','..c..uw.','..u..r..','.....r..','.....w..','...op...','...cu...','r......w','r......w'])
stamp(outer,32,20,['vllvvvll','vlv..lvv','.v...v.v','.l...v..','.v......','........'])
for(const [u,v] of [[40,16],[32,48]]){
 cube(u,v,4,12,4,'t','s',[
 'rrrt ytty trrr rtty','rwwr trrt trwr rrrt','wwwr rrwr rwww wrrw','wrww wrrw wrrw wrww',
 'uucu cocc uccu uccu','ddms ddmd mmdd ddmd','dmmh hfmh hmmh mmdd','dmmh mmhm hmmd dmmd',
 'dddm mddm mmmm dmdd','mmmd mhhm mhmm ddmm','mdmm mmdm ddmm mmdd','dsdd dssd ddsd dsdd'])
 stamp(outer,u+4,v+4,['vlvv','lv.v','v..l','...v'])
}
// Undersides of the fists face the player during the zombie attack pose.
stamp(base,48,16,['dmds','mhmm','hkbk','dkks'])
stamp(base,40,48,['dsdm','mdhm','hfhm','dmds'])
stamp(base,44,22,['dkbk','skbk','dkbk','mhmd'])
stamp(base,36,23,['mdvh','mldd','dalm','mdmd'])
stamp(glow,37,57,['j'])
stamp(outer,36,52,['vlll','llvl','v.lv','..v.','..l.','..v.'])
for(const [u,v] of [[0,16],[16,48]]){
 cube(u,v,4,12,4,'q','x',[
 'wwww rrww wwwq wrrw','wwqq wrwq qwww rwww','qqww wwrq qwrw wwqw','wwrw rwwq wwww wrrw',
 'wwrw wrrw wqqw wrrw','wwqw wrww wwww wqww','qqww wwwq qwww wwqq','dddm mddm mmdd dmmd',
 'ddmm hmmh mmdm mmdd','sdmm mmhm mmds dmmd','ddmm mhmm mdmm mmds','ssdd ddds sddd ddds'])
 stamp(outer,u+4,v+4,['rw..','r...','....','....','....','....','w.rw','..r.'])
}
stamp(base,4,25,['rdmd','whhm','mdhm','dhdd'])
stamp(base,20,28,['skbd','dkbd','mkbm','mdmm'])
stamp(outer,20,53,['.wwr','.r.w','.w..','....'])
for(const [suffix,map] of [['',base],['_outer',outer],['_eyes',glow]])
 png(root+suffix+'.png',64,64,(x,y)=>map[x+y*64])
