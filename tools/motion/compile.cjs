'use strict';

// Compile vector keyframes, never images. Each record is independently
// deflated so opening one club requires no other club's display lists.
const fs = require('node:fs'), path = require('node:path'), zlib = require('node:zlib');
const draw = require('./clubs.cjs');
const timing = fs.readFileSync(path.join(__dirname,'timing.tsv'),'utf8').trim().split(/\r?\n/);
const pieces = {witch:6, knight:7, black:8, bulls:9};
const frames = [60,36,30];
class Canvas {
  constructor() {
    this.data=[];
    this.stack=[];
    this.globalAlpha=1;
    this.lineWidth=1;
    this.lineDashOffset=0;
    this.images=0; this.mask=0;
    this.rigid=true;
  }
  byte(n) {
    if(!Number.isInteger(n)||n<0||n>255) throw Error('byte '+n);
    this.data.push(n);
  }
  numbers(values,precision=64) {
    for(const v of values) {
      const n=Math.round(v*precision);
      if(!Number.isFinite(n)||n< -32768||n>32767) throw Error('coordinate '+v+' at '+precision);
      this.data.push(n>>8 & 255,n&255);
    }
  }
  save() {
    this.stack.push([this.globalAlpha,this.lineWidth,this.dash,this.lineDashOffset,this.rigid]);
    this.byte(1);
  }
  restore() {
    [this.globalAlpha,this.lineWidth,this.dash,this.lineDashOffset,this.rigid]=this.stack.pop();
    this.byte(2);
  }
  translate(x,y) { if(x||y) { this.byte(3); this.numbers([x,y]); } }
  rotate(angle) {
    if(angle) {
      this.byte(4);
      this.numbers([angle%(2*Math.PI)],4096);
    }
  }
  scale(x,y) {
    if(x===1&&y===1)return;
    this.rigid=this.rigid && x===y && x>0;
    this.byte(5);
    this.numbers([x,y],512);
  }
  drawImage(id,x,y,w,h) {
    if(!this.rigid || x || y || w!==h || ![100,300].includes(w)) throw Error('Non-rigid badge');
    this.images++;
    this.byte(6);
    const piece=typeof id==="string"?pieces[id]:id;
    this.mask=Math.max(this.mask,piece);
    this.byte((w===100?16:0)+piece);
    this.byte(Math.round(255*this.globalAlpha));
  }
  clearRect(...v) { this.byte(7); this.numbers(v); }
  path(p) {
    this.byte(p.ops.length);
    for(const [id,...values] of p.ops) {
      this.byte(id);
      this.numbers(values);
    }
  }
  clip(p,mode) { this.byte(mode==='evenodd'?9:8); this.path(p); }
  setLineDash(dash) { this.dash=dash; }
  createRadialGradient(x,y,_,a,b,r) {
    return {kind:3,box:[x,y,r],addColorStop(i,col) { if(i===0)this.start=col; }};
  }
  createLinearGradient(...box) {
    return {kind:4,box,addColorStop(i,col) { if(i===0)this.start=col; else this.end=col; }};
  }
  rgb(v) {
    let value=v.slice(1);
    if(value.length===3) value=[...value].map(c=>c+c).join('');
    if(!/^[0-9a-f]{6}([0-9a-f]{2})?$/i.test(value)) throw Error('color '+v);
    for(let i=0;i<6;i+=2)this.byte(parseInt(value.slice(i,i+2),16));
  }
  paint(v) {
    this.byte(Math.round(255*this.globalAlpha));
    if(typeof v==='string') { this.byte(0); this.rgb(v); }
    else if(Array.isArray(v)) { this.byte(1); for(const x of v)this.rgb(x); }
    else if(v.kind) {
      this.byte(v.kind); this.numbers(v.box); this.rgb(v.start);
      if(v.end)this.rgb(v.end);
    } else { this.byte(2); this.numbers([v.x,v.y]); }
  }
  fill(p) { this.byte(10); this.paint(this.fillStyle); this.path(p); }
  stroke(p) {
    this.byte(this.dash?12:11);
    this.numbers([this.lineWidth]);
    if(this.dash)this.numbers([this.dash[0],this.lineDashOffset],16);
    this.paint(this.strokeStyle); this.path(p);
  }
}

function compile([id,ms,score,color]) {
  const head=Buffer.alloc(5+4*frames.reduce((a,b)=>a+b));
  head.writeUInt16BE(+ms); head.writeUInt16BE(+score,2);
  let pos=5, offset=head.length;
  const data=[head];
  for (let mode=0;mode<frames.length;mode++) {
    for (let i=1;i<=frames[mode];i++) {
      const c=new Canvas();
      draw(c,id,i/(frames[mode]+1),mode===2,mode===1,{color});
      head[4]=Math.max(head[4],c.mask);
      if(!c.images || c.stack.length)throw Error('Unbalanced frame '+id+'/'+mode+'/'+i);
      head.writeUInt32BE(offset,pos); pos+=4;
      c.byte(0);
      const frame=Buffer.from(c.data);
      data.push(frame); offset+=frame.length;
    }
  }
  if(offset>512*1024) throw Error('Display list too large '+id);
  return zlib.deflateSync(Buffer.concat(data),{level:9});
}

const ids=new Set(), index=Buffer.alloc(8+12*timing.length), chunks=[index];
index.write('SDC1'); index.writeUInt32BE(timing.length,4);
let cursor=8, offset=index.length;
for(const row of timing) {
  const item=row.split('\t'), id=Number(item[0]);
  if(!Number.isSafeInteger(id)||ids.has(id))throw Error('Bad club id '+id);
  ids.add(id);
  try {
    const data=compile(item);
    index.writeUInt32BE(id,cursor);
    index.writeUInt32BE(offset,cursor+4);
    index.writeUInt32BE(data.length,cursor+8);
    cursor+=12; offset+=data.length;
    chunks.push(data);
  } catch(e) { console.error('Club '+id); throw e; }
}
if (ids.size!==457)throw Error('Check club roster');
fs.mkdirSync(process.argv[2],{recursive:true});
fs.writeFileSync(path.join(process.argv[2],'clubs.motion'),Buffer.concat(chunks));
console.log(ids.size+' club animations, '+offset+' bytes');
