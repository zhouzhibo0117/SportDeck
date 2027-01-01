// Read only local, digest-pinned files. Never fetch or publish artwork.
'use strict';
const fs = require('node:fs');
const path = require('node:path');
const crypto = require('node:crypto');
const { Resvg } = require('@resvg/resvg-js');
const [input, out] = process.argv.slice(2);
const dir = path.join(out, 'drawable-nodpi');
fs.mkdirSync(dir, {recursive: true});
fs.mkdirSync(path.join(out, 'values'), {recursive: true});
const aliases = [], keys = new Set();
let vectors = 0, rendered = 0, bitmaps = 0;

const fix = x => String(Math.round(x * 1000) / 1000);
function multiply([a,b,c,d,e,f], [g,h,i,j,k,l]) {
  return [a*g+c*h, b*g+d*h, a*i+c*j, b*i+d*j, a*k+c*l+e, b*k+d*l+f];
}

// Resvg normalizes CSS and shapes. Limit the native conversion to flat paths and
// affine groups. For masks, gradients or unsupported shapes use Resvg's own pixels.
function vector(svg) {
  const groups = [], paths = [];
  for (const [, close, tag, body, single] of svg.matchAll(/<(\/?)(\w+)([^>]*?)(\/?)>/g)) {
    if (close) {
      if (tag === 'g' || tag === 'svg') groups.pop();
      continue;
    }
    const attrs = Object.fromEntries([...body.matchAll(/([\w-]+)="([^"]*)"/g)].map(m=>[m[1],m[2]]));
    if (tag === 'svg') {
      const [x,y,w,h] = attrs.viewBox.split(' ').map(Number), s = 512 / Math.max(w,h);
      groups.push([s,0,0,s,(512-w*s)/2-x*s,(512-h*s)/2-y*s]);
    } else if (tag === 'g') {
      if (Object.keys(attrs).some(k=>!['id','transform'].includes(k))) return null;
      let parent = groups.at(-1);
      if (attrs.transform) {
        const m = /^matrix\(([^)]+)\)$/.exec(attrs.transform);
        if (!m || m[1].split(' ').length !== 6) return null;
        parent = multiply(parent, m[1].split(' ').map(Number));
      }
      if (!single) groups.push(parent);
    } else if (tag === 'path') {
      if (attrs.visibility === 'hidden') continue;
      if (Object.keys(attrs).some(k=>!['id','d','fill','fill-rule','fill-opacity','stroke',
        'stroke-width','stroke-linecap','stroke-miterlimit'].includes(k))) return null;
      const [a,b,c,d,e,f] = groups.at(-1);
      if (!attrs.d || /[^MLQCZ.0-9 e+\-]/.test(attrs.d)) return null;
      let line = '<path';
      if (attrs.fill !== 'none' && attrs['fill-opacity'] !== '0') {
        if (attrs['fill-opacity'] || !/^#[a-f0-9]{6}$/i.test(attrs.fill)) return null;
        line += ' android:fillColor="' + attrs.fill + '"';
        if (attrs['fill-rule'] === 'evenodd') line += ' android:fillType="evenOdd"';
      }
      if (attrs.stroke !== 'none') {
        const sx = Math.hypot(a,b), sy = Math.hypot(c,d);
        if (!/^#[a-f0-9]{6}$/i.test(attrs.stroke) || Math.abs(sx-sy)>0.001) return null;
        line += ' android:strokeColor="' + attrs.stroke + '" android:strokeWidth="' +
            fix((attrs['stroke-width'] || 1)*sx) + '"';
        if (attrs['stroke-linecap']) line += ' android:strokeLineCap="'+attrs['stroke-linecap']+'"';
        if (attrs['stroke-miterlimit']) line += ' android:strokeMiterLimit="'+attrs['stroke-miterlimit']+'"';
      }
      if (line === '<path') continue;
      const tokens = attrs.d.trim().split(/\s+/), data = [];
      for (let i=0; i<tokens.length; i++) {
        if (/^[MLQCZ]$/.test(tokens[i])) {data.push(tokens[i]);continue;}
        const x=Number(tokens[i]), y=Number(tokens[++i]);
        if (!Number.isFinite(x+y)) return null;
        data.push(fix(a*x+c*y+e)+','+fix(b*x+d*y+f));
      }
      const commands = data.join(' ');
      if (commands.length > 31000) return null;
      paths.push(line+' android:pathData="'+commands+'"/>');
    } else if (tag !== 'defs' || !single) return null;
  }
  // Cap the work of the on-device parser on a cold cache.
  if (!paths.length || paths.length>550 || groups.length || svg.length>260000) return null;
  return '<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="512dp" '+
    'android:height="512dp" android:viewportWidth="512" android:viewportHeight="512">\n'+
    paths.join('\n')+'\n</vector>\n';
}

function unique(key) {
  if (keys.has(key)) throw Error('Duplicate crest '+key);
  keys.add(key);
}
function digest(bytes) {
  return crypto.createHash('sha256').update(bytes).digest('hex');
}

function read(key, ext, expected, root=input) {
  if (ext !== '.png' && ext !== '.svg') throw Error(key);
  const file = path.join(root,key+ext);
  if (!fs.lstatSync(file).isFile()) throw Error(file);
  const bytes = fs.readFileSync(file);
  if (digest(bytes) !== expected) throw Error(key);
  return bytes;
}

// The SVG parser's normalized paths are pinned too. Changing a source or parser must
// never silently move a wordmark's colour onto a different part of the team crest.
function palette(xml, recipe) {
  const inks = new Map();
  for (const rule of recipe.split(' ')) {
    const m = /^([0-9,-]+)=([0-9a-f]{6})$/.exec(rule);
    if (!m) throw Error(rule);
    for (const range of m[1].split(',')) {
      const [a,b=a] = range.split('-').map(Number);
      if (!/^\d+(-\d+)?$/.test(range) || a>b || b>=10000) throw Error(range);
      for (let i=a; i<=b; i++) {
        if (inks.has(i)) throw Error('Duplicate path '+i);
        inks.set(i,m[2]);
      }
    }
  }
  let index = 0;
  const dark = xml.replace(/<path [^>]+>/g, tag => {
    const i = index++, color = inks.get(i);
    if (!color) return tag;
    if (!/ fill="#[0-9a-f]{6}"/.test(tag)) throw Error('Missing flat fill on path '+i);
    inks.delete(i);
    return tag.replace(/ fill="#[0-9a-f]{6}"/, ' fill="#'+color+'"');
  });
  if (inks.size || dark === xml) throw Error('Invalid night palette');
  return dark;
}

// For indexed club art, lift only the specified ink, fading through antialiased shades.
// A minimum radius keeps perimeter lettering distinct from a matching shield centre.
function rasterInk(bytes, recipe) {
  const m = /^ink:([0-9a-f]{6})=([0-9a-f]{6})@(\d{1,2})$/.exec(recipe);
  if (!m) throw Error(recipe);
  const from = Buffer.from(m[1],'hex'), to = Buffer.from(m[2],'hex'), radius = +m[3]/100;
  const {PNG} = require('pngjs');
  const image = PNG.sync.read(bytes);
  const {width:w, height:h, data} = image;
  let count = 0;
  for (let y=0; y<h; y++) for (let x=0; x<w; x++) {
    const i=(y*w+x)*4;
    if (!data[i+3] || (radius && Math.hypot(x/w-0.5, y/h-0.5)<radius)) continue;
    const delta=Math.max(Math.abs(data[i]-from[0]),Math.abs(data[i+1]-from[1]),Math.abs(data[i+2]-from[2]));
    if (delta>=84) continue;
    const weight=1-delta/84;
    for (let j=0; j<3; j++) data[i+j]=Math.round(data[i+j]*(1-weight)+to[j]*weight);
    count++;
  }
  if (!count) throw Error('No matching ink in '+recipe);
  return PNG.sync.write(image);
}

const prefs = {font:{loadSystemFonts:false},fitTo:{mode:'width',value:640}};
// The third column drops entire printer marks. The fourth cuts through underlying
// paint where a traced SVG filled a letter counter with white. These are different
// operations. Never colour-key an entire drawing or assume a background colour.
function indices(value) {
  if (value === '-') return new Set();
  if (!/^\d+(,\d+)*$/.test(value)) throw Error('Invalid SVG path set');
  const set = new Set(value.split(',').map(Number));
  if (set.size !== value.split(',').length) throw Error('Duplicate SVG path');
  return set;
}
const trim = new Map();
for (const [key, hash, remove, holes='-', inks='-', nightRemove='-'] of rows('beta_trim.tsv')) {
  if (trim.has(key)) throw Error('Duplicate outline recipe '+key);
  trim.set(key,{hash,remove,holes,inks,nightRemove});
}
function clean(key, base, art) {
  const spec = trim.get(key);
  if (!spec) return art;
  if (digest(base.toString()) !== spec.hash) throw Error('Changed outlines '+key);
  const omit = indices(spec.remove), holes = indices(spec.holes);
  if (base !== art) for (const n of indices(spec.nightRemove)) omit.add(n);
  let xml = art.toString();
  if (spec.inks !== '-') {
    xml = palette(base.toString(),spec.inks);
    if (art !== base) xml = palette(xml,night.get(key).recipe);
  }
  let at = 0;
  const cuts = [];
  let body = xml.replace(/<path [^>]+>/g, tag=>{
    const i = at++;
    if (omit.delete(i)) return '';
    if (!holes.delete(i)) return tag;
    if (!tag.includes('stroke="none"') || !/ fill="#[0-9a-f]{6}"/.test(tag))
      throw Error('Expected flat counter '+key);
    cuts.push(tag.replace(/ fill="#[0-9a-f]{6}"/,' fill="#000000"'));
    return '';
  });
  if (omit.size || holes.size) throw Error('Missing trim path '+key);
  if (cuts.length) {
    if (/transform=|<mask|<clipPath/.test(xml)) throw Error('Transformed counter '+key);
    const [x,y,w,h] = xml.match(/viewBox="([^"]+)"/)[1].split(' ');
    const bounds='x="'+x+'" y="'+y+'" width="'+w+'" height="'+h+'"';
    body=body.replace(/^(<svg [^>]+>)([\s\S]*)<\/svg>\s*$/, (_, header, drawing) =>
      header+'<defs><mask id="counter" maskUnits="userSpaceOnUse" '+bounds+'>'+
      '<rect '+bounds+' fill="white"/>'+cuts.join('')+'</mask></defs>'+
      '<g mask="url(#counter)">'+drawing+'</g></svg>');
  }
  return new Resvg(body,prefs);
}
// 512 is the largest edge requested by the TV. Integrate the source pixel
// footprint in premultiplied alpha before packing, including transparent margins.
function screenPng(bytes) {
  const limit = 512;
  if (Math.max(bytes.readUInt32BE(16), bytes.readUInt32BE(20)) <= limit) return bytes;
  const {PNG} = require('pngjs');
  const {width:w, height:h, data} = PNG.sync.read(bytes);
  const scale = limit/Math.max(w,h);
  const width = Math.round(w*scale), height = Math.round(h*scale);
  const image = new PNG({width, height});
  for (let y=0; y<height; y++) for (let x=0; x<width; x++) {
    const x0=x*w/width, x1=(x+1)*w/width, y0=y*h/height, y1=(y+1)*h/height;
    let a=0, r=0, g=0, b=0;
    for (let j=Math.floor(y0); j<y1; j++) for (let i=Math.floor(x0); i<x1; i++) {
      const k=(j*w+i)*4;
      const mass=(Math.min(x1,i+1)-Math.max(x0,i))*(Math.min(y1,j+1)-Math.max(y0,j))*data[k+3];
      a+=mass;
      r+=mass*data[k];
      g+=mass*data[k+1];
      b+=mass*data[k+2];
    }
    const k=(y*width+x)*4;
    if (a>0) {
      image.data[k]=Math.round(r/a);
      image.data[k+1]=Math.round(g/a);
      image.data[k+2]=Math.round(b/a);
      image.data[k+3]=Math.round(a/((x1-x0)*(y1-y0)));
    } else image.data.fill(0,k,k+4);
  }
  return PNG.sync.write(image);
}

function emit(key, last, suffix, art) {
  const name=key+suffix, dest=path.join(dir,'crest_'+name);
  unique(name);
  if (Buffer.isBuffer(art)) {
    fs.writeFileSync(dest+'.png',screenPng(art));
    bitmaps++;
  } else {
    const xml = vector(art.toString());
    if (xml) {fs.writeFileSync(dest+'.xml',xml);vectors++;}
    else {
      // Rasterize masked or shaded designs once at the largest size a TV requests.
      const mode=art.width >= art.height ? 'width' : 'height';
      const raster=new Resvg(art.toString(),{...prefs,fitTo:{mode,value:512}});
      fs.writeFileSync(dest+'.png',raster.render().asPng());
      rendered++;
    }
  }
  if (last === '-') return;
  const start = Number(key.slice(-4));
  if (!key.startsWith('nba_') || !(start <= Number(last) && Number(last) <= 2026)) throw Error(key);
  for (let y=start+1; y<=Number(last); y++) {
    const alias = key.slice(0,-4)+y+suffix;
    unique(alias);
    aliases.push('<item type="drawable" name="crest_'+alias+'">@drawable/crest_'+name+'</item>');
  }
}

function rows(file) {
  return fs.readFileSync(path.join(__dirname,file),'utf8').trim().split('\n').map(s=>s.split('\t'));
}
const night = new Map();
for (const [key,hash,recipe] of rows('beta_night.tsv')) {
  if (night.has(key)) throw Error('Duplicate night crest '+key);
  night.set(key,{hash,recipe});
}
for (const [key,last,hash,url] of rows('beta_crests.tsv')) {
  if (!/^(?:nba_[a-z]{3}_\d{4}|flag_\d+|league_(?:\d+|nba)(?:_dark)?|club_\d+(?:_dark|_\d{4})?)$/.test(key)) throw Error(key);
  // ESPN combiner sources carry resizer options after the literal image path.
  const ext = path.extname(key.startsWith('league_') ? url.split('&',1)[0] : url);
  const bytes = read(key,ext,hash);
  const base = ext === '.svg' ? new Resvg(bytes,prefs) : bytes;
  emit(key,last,'',clean(key,base,base));
  const style = night.get(key);
  if (!style) continue;
  let dark;
  if (/^https:\/\/cdn\.nba\.com\/logos\/nba\/\d+\/global\/D\/logo\.svg$/.test(style.recipe)) {
    if (!key.startsWith('nba_') || last !== '2026') throw Error(key);
    dark = new Resvg(read(key+'_night','.svg',style.hash),prefs);
  } else if (style.recipe.startsWith('ink:')) {
    if (ext !== '.png' || hash !== style.hash) throw Error('Changed raster '+key);
    dark = rasterInk(bytes,style.recipe);
  } else {
    if (ext !== '.svg' || digest(base.toString()) !== style.hash) throw Error('Changed paths '+key);
    dark = new Resvg(palette(base.toString(),style.recipe),prefs);
  }
  emit(key,last,'_night',clean(key,base,dark));
  night.delete(key);
}
for (const key of trim.keys()) if (!keys.has(key)) throw Error('Unknown trim '+key);
if (night.size) throw Error('Unknown night crest '+[...night.keys()]);
fs.writeFileSync(path.join(out,'values','crests.xml'),'<resources>\n'+aliases.join('\n')+'\n</resources>');
console.log('Crests:',vectors,'native vectors,',rendered,'SVG renders,',bitmaps,'PNGs,',aliases.length,'aliases');

const prizes = process.argv.includes('--prizes') && process.env.SPORTDECK_BETA_PRIZES;
if (prizes) {
  const {PNG} = require('pngjs');
  const names = new Set();
  for (const [key,hash] of rows('beta_prizes.tsv')) {
    if (!/^prize_[a-z0-9_]+$/.test(key) || names.has(key)) throw Error('Invalid prize '+key);
    const bytes = read(key,'.png',hash,prizes);
    const {width,height,data} = PNG.sync.read(bytes);
    if (Math.max(width,height)<128 || Math.max(width,height)>2048 ||
        ![0,width-1,width*(height-1),width*height-1].every(at=>data[at*4+3]===0))
      throw Error('Invalid prize bounds or opaque corners '+key);
    fs.writeFileSync(path.join(dir,key+'.png'),screenPng(bytes));
    names.add(key);
  }
  console.log('Beta award images:',names.size);
}

// Coded URLs are additional exact matches. Dated resources always take precedence.
// Deduplicate only by pinned input digest; preserve separate names for each provider and theme.
async function snapshotPack() {
  const sharp = require('sharp');
  const links = [], entries = new Map();
  function link(name, blob, hash, ink) {
    unique('snapshot_' + name);
    links.push('<item type="drawable" name="snapshot_'+name+'">@drawable/'+blob+'</item>');
    if (!entries.has(blob)) entries.set(blob, {hash, ink});
  }
  for (const [name,hash,url,recipe] of rows('crest_sources.tsv')) {
    if (!/^(?:nba|soccer|countries|fotmob)_[a-z0-9_]+$/.test(name) || !/^[0-9a-f]{64}$/.test(hash))
      throw Error('Invalid crest input '+name);
    link(name,'provider_'+hash,hash,null);
    if (recipe !== '-') link(name+'_night','provider_'+name+'_night',hash,recipe);
  }
  fs.writeFileSync(path.join(out,'values','sources.xml'),'<resources>\n'+links.join('\n')+'\n</resources>');
  const queue = [...entries];
  async function build() {
    while (queue.length) {
      const [name,{hash,ink}] = queue.pop();
      const file = path.join(input,'provider',hash);
      if (!fs.lstatSync(file).isFile()) throw Error('Not a regular file '+name);
      let bytes = fs.readFileSync(file);
      if (digest(bytes) !== hash) throw Error('Changed crest '+name);
      if (ink) bytes = rasterInk(bytes,ink);
      // Read the actual format, including historic GIF responses at .png URLs.
      const image = sharp(bytes, {limitInputPixels: 4096*4096});
      const meta = await image.metadata();
      if (!['gif','jpeg','png'].includes(meta.format) || (meta.pages || 1) !== 1 ||
          Math.min(meta.width,meta.height)<16) throw Error('Invalid crest '+name);
      await image.resize({width:512,height:512,fit:'inside',withoutEnlargement:true})
        .webp({lossless:true,effort:4}).toFile(path.join(dir,name+'.webp'));
    }
  }
  // Lossless compression of large master rasters keeps the complete pack below the OTA limit.
  // Retain a PNG when it is smaller. Android draws the native vectors without rasterization.
  const png = fs.readdirSync(dir).filter(n => n.startsWith('crest_') && n.endsWith('.png'));
  async function compress() {
    while (png.length) {
      const file = path.join(dir,png.pop());
      const source = fs.readFileSync(file);
      const webp = await sharp(source).webp({lossless:true, effort:4}).toBuffer();
      if (webp.length < source.length) {
        fs.writeFileSync(file.slice(0,-4)+'.webp',webp);
        fs.unlinkSync(file);
      }
    }
  }
  await Promise.all(Array.from({length:4},build).concat([compress(),compress()]));
  console.log('Additional crest variants:',links.length,'references,',entries.size,'files');
}
if (process.argv.includes('--full')) snapshotPack().catch(e => {console.error(e);process.exitCode=1;});
