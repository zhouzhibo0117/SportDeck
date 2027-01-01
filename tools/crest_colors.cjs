// node tools/crest_colors.cjs <local crest directory> [--check]
// Use the same sharp/libvips installation as the offline badge build. Never download art.
'use strict';
const fs = require('node:fs');
const path = require('node:path');
const crypto = require('node:crypto');
const sharp = require('sharp');

const [root, mode] = process.argv.slice(2);
if (!root || (mode && mode !== '--check') || process.argv.length > 4)
  throw Error('Expected a local crest directory and optional --check');
const destination = path.resolve(__dirname, '../core/src/main/java/tv/sportdeck/CrestColors.java');
const jobs = [];
function table(file) {
  return fs.readFileSync(path.join(__dirname, file), 'utf8')
    .trim().split(/\r?\n/).map(row => row.split('\t'));
}
for (const [key, hash] of table('crest_sources.tsv')) {
  if (!/^(nba|soccer|countries|fotmob)_[a-z0-9_]+$/.test(key) || key.endsWith('_dark')) continue;
  jobs.push({key, hash, file: path.join(root, 'provider', hash)});
}
for (const [key, last, hash, url] of table('beta_crests.tsv')) {
  // Competition badges and dark variants are not independent team identities.
  if (!/^(nba_[a-z]{3}_\d{4}|club_\d+(_\d{4})?|flag_\d+)$/.test(key)) continue;
  const ext = path.extname(url);
  if (ext !== '.png' && ext !== '.svg') throw Error('Unknown badge format ' + key);
  jobs.push({key, hash, file: path.join(root, key + ext), last});
}

function swatches(raw) {
  const bins = new Map();
  let count = 0;
  for (let i = 0; i < raw.length; i += 4) {
    const r = raw[i], g = raw[i + 1], b = raw[i + 2];
    if (raw[i + 3] < 225) continue;
    count++;
    const peak = Math.max(r, g, b);
    if (peak - Math.min(r, g, b) < 34 || peak < 75) continue;
    const key = (r >> 5) * 64 + (g >> 5) * 8 + (b >> 5);
    const bin = bins.get(key) || {r: 0, g: 0, b: 0, n: 0};
    bin.r += r;
    bin.g += g;
    bin.b += b;
    bin.n++;
    bins.set(key, bin);
  }
  const candidates = [...bins.values()]
    .filter(v => v.n >= Math.max(10, count * .04))
    .sort((a, b) => b.n - a.n)
    .map(v => [v.r, v.g, v.b].map(c => Math.round(c / v.n)));
  if (!candidates.length) return '';
  const [main] = candidates;
  const other = candidates.find(c => Math.hypot(...c.map((x, i) => x - main[i])) >= 105);
  const rgb = c => c.map(x => x.toString(16).padStart(2, '0')).join('');
  return rgb(main) + (other ? rgb(other) : '');
}

async function sample(job) {
  const {file, hash, key} = job;
  if (!/^[0-9a-f]{64}$/.test(hash) || !fs.lstatSync(file).isFile())
    throw Error('Missing or nonregular input ' + key);
  const bytes = fs.readFileSync(file);
  if (crypto.createHash('sha256').update(bytes).digest('hex') !== hash)
    throw Error('Changed input ' + key);
  const {data, info} = await sharp(bytes, {limitInputPixels: 4096 * 4096})
    .resize(80, 80, {fit: 'inside'}).ensureAlpha().raw().toBuffer({resolveWithObject: true});
  if (info.channels !== 4) throw Error('Expected RGBA ' + key);
  job.colors = swatches(data);
}

// Preserve season aliases from the packaged drawables. A missing year stays missing.
function emit(name, basketball) {
  const lines = [], seen = new Set();
  let line = '';
  for (const {key, last, colors} of jobs) {
    if (!colors || key.startsWith('nba_') !== basketball) continue;
    const keys = [];
    if (basketball && last && last !== '-') {
      const first = Number(key.slice(-4)), end = Number(last);
      if (!(first >= 1947 && end >= first && end <= 2099)) throw Error('Invalid range ' + key);
      for (let year = first; year <= end; year++) keys.push(key.slice(0, -4) + year);
    } else keys.push(key);
    for (const resource of keys) {
      if (seen.has(resource)) throw Error('Duplicate record ' + resource);
      seen.add(resource);
      const record = ' ' + resource + ':' + colors;
      if (line.length + record.length > 185) {
        lines.push(line);
        line = '';
      }
      line += record;
    }
  }
  lines.push(line + ' ');
  if (lines.join('').length > 65535) throw Error('Split the ' + name + ' string constant');
  return '  private static final String ' + name + ' =\n      "' +
    lines.join('"\n          + "') + '";\n\n';
}

const header = `package tv.sportdeck;

/**
 * Offline chart fallback keyed by exact badge artwork. No URL guessing or image requests.
 * Swatches are sampled from the SHA-256 verified inputs in crest_sources.tsv and beta_crests.tsv.
 * In an 80 px fit, count opaque saturated pixels in 32-level RGB bins. Use mean colours of the
 * most frequent bins covering at least 4% of opaque pixels. Keep a distinct second hue if present.
 * Neutral marks without a clear colour are omitted. The two tables avoid runtime map allocations.
 */
final class CrestColors {
  private CrestColors() {}

  static int swatch(String logo, boolean second) {
    if (logo == null || logo.isEmpty()) return 0;
    String key = SeasonMarks.resource(logo);
    if (key == null) key = CrestIndex.provider(logo);
    if (key == null) return 0;
    if (key.endsWith("_dark")) key = key.substring(0, key.length() - 5);
    String source = key.startsWith("nba_") ? BASKETBALL : FOOTBALL;
    int pos = source.indexOf(" " + key + ":");
    if (pos < 0) return 0;
    int start = pos + key.length() + 2 + (second ? 6 : 0);
    if (source.charAt(start) == ' ') return 0;
    return 0xff000000 | Integer.parseInt(source.substring(start, start + 6), 16);
  }

`;

async function main() {
  let next = 0;
  async function worker() {
    while (next < jobs.length) await sample(jobs[next++]);
  }
  await Promise.all(Array.from({length: 5}, worker));
  jobs.sort((a, b) => a.key < b.key ? -1 : a.key > b.key ? 1 : 0);
  const source = header + emit('BASKETBALL', true) + emit('FOOTBALL', false) + '}\n';
  if (mode === '--check') {
    if (fs.readFileSync(destination, 'utf8') !== source) throw Error('Outdated crest colours');
  } else fs.writeFileSync(destination, source);
  console.log('Chart fallback', jobs.filter(job => job.colors).length, 'of', jobs.length,
    'pinned badge inputs', mode === '--check' ? 'verified' : 'written');
}
main().catch(error => { console.error(error.message); process.exitCode = 1; });
