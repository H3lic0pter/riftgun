import { mkdirSync, writeFileSync } from 'node:fs'
import { deflateSync, crc32 } from 'node:zlib'
import { dirname } from 'node:path'
function write(path, bytes) {
  mkdirSync(dirname(path),{recursive:true})
  writeFileSync(path,bytes)
}
const word = n => { const b=Buffer.alloc(4); b.writeUInt32BE(n); return b }
function chunk(type,data) {
  const payload = Buffer.concat([Buffer.from(type),data])
  return Buffer.concat([word(data.length),payload,word(crc32(payload))])
}
export function png(path,w,h,pixel) {
  const raw = Buffer.alloc((w*4+1)*h)
  for(let y=0;y<h;y++) for(let x=0;x<w;x++) {
    const c=pixel(x,y)
    if(c!=null) raw.writeUInt32BE(c*256+255,y*(w*4+1)+1+x*4)
  }
  write(path,Buffer.concat([Buffer.from('89504e470d0a1a0a','hex'),
    chunk('IHDR',Buffer.concat([word(w),word(h),Buffer.from([8,6,0,0,0])])),
    chunk('IDAT',deflateSync(raw)),chunk('IEND',Buffer.alloc(0))]))
}
