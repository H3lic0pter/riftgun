// Two suns struck into a plain, stepped rim. One symbol per inventory pixel.
import { png } from './pixel-png.mjs'
const colors={a:0x50243a,b:0x8f4123,c:0xc97522,d:0xf5a32a,e:0xffd347,f:0xffef90,g:0xfffbd3}
const rows=[
  '.....aaaaaa.....',
  '...aaffffeeaa...',
  '..afeeccccdeea..',
  '.afecbaaaabcdda.',
  '.aebaaaaaffacda.',
  'afcaaaaafggfacda',
  'aebaaeeafggfaada',
  'aeaaffeeaffaaada',
  'aeaefeeedaaaabda',
  'aebeeeeedaaabcda',
  'adcaedddaaaabeda',
  '.adbaaaaaaabeda.',
  '.acdcbaaabcdeca.',
  '..acddeeeeddca..',
  '...aabccccbaa...',
  '.....aaaaaa.....'
]
if(rows.length!==16 || rows.some(row=>row.length!==16)) throw Error('Coin must be 16x16')
png('versions/1.21.1/src/main/resources/assets/riftgun/textures/item/eclipse_coin.png',16,16,(x,y)=>colors[rows[y][x]])
