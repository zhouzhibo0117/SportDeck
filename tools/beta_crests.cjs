// Optional private Beta build. Read only local, digest-pinned files. Never fetch or publish artwork.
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

function read(key, ext, expected) {
  if (ext !== '.png' && ext !== '.svg') throw Error(key);
  const file = path.join(input,key+ext);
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
function emit(key, last, suffix, art) {
  const name=key+suffix, dest=path.join(dir,'crest_'+name);
  unique(name);
  if (Buffer.isBuffer(art)) {
    fs.writeFileSync(dest+'.png',art);
    bitmaps++;
  } else {
    const xml = vector(art.toString());
    if (xml) {fs.writeFileSync(dest+'.xml',xml);vectors++;}
    else {fs.writeFileSync(dest+'.png',art.render().asPng());rendered++;}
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
  if (!/^(?:nba_[a-z]{3}_\d{4}|league_\d+(?:_dark)?|club_\d+(?:_dark|_\d{4})?)$/.test(key)) throw Error(key);
  const ext = path.extname(url);
  const bytes = read(key,ext,hash);
  const base = ext === '.svg' ? new Resvg(bytes,prefs) : bytes;
  emit(key,last,'',base);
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
  emit(key,last,'_night',dark);
  night.delete(key);
}
if (night.size) throw Error('Unknown night crest '+[...night.keys()]);
fs.writeFileSync(path.join(out,'values','crests.xml'),'<resources>\n'+aliases.join('\n')+'\n</resources>');
console.log('Beta crests:',vectors,'native vectors,',rendered,'SVG renders,',bitmaps,'PNGs,',aliases.length,'aliases');
