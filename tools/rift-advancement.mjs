import {png} from './pixel-png.mjs'

// The vanilla advancement tab repeats a single 16px tile. Broken arcs surround a dim rift.
const stone=[0x111b20,0x152126,0x18262a,0x1b292c]
const rows=[
 '        ..      ',
 '..    ..**..    ',
 '  .  .*+..+*.   ',
 '   ..*+....+*.  ',
 '    .+..  ..+.  ',
 '   .*..    .*.  ',
 '   .+.     .+.  ',
 '   .+.    ..*.  ',
 '  .*..    .+.   ',
 '  .+.     .+.   ',
 '  .*.    ..*.   ',
 '  .+..  ..+.    ',
 '  .*+....+*..   ',
 '   .*+..+*.  .  ',
 '    ..**..    ..',
 '      ..        ']
png('versions/1.21.1/src/main/resources/assets/riftgun/textures/gui/advancements/rift.png',16,16,(x,y)=>{
 const v=rows[y][x]
 if(v==='*')return 0x204041
 if(v==='+')return 0x1a3235
 if(v==='.')return 0x111e21
 return stone[(x*13+y*7+(x^y)*3+(x*y>>2))&3]
})
