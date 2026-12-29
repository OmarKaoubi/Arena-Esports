// Télécharge les visuels officiels des jeux (éditeurs, API publiques) dans public/games/official.
// Ils ne sont pas publiés dans le dépôt : voir Documentation/ASSETS.md. Lancé par le Dockerfile, ou à la main :
//   node scripts/fetch-game-assets.mjs
// Un visuel absent n'empêche jamais la construction : le site affiche alors son propre dessin (public/games/<jeu>.svg).
import { existsSync } from 'node:fs';
import { mkdir, readFile, writeFile } from 'node:fs/promises';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import sharp from 'sharp';

const here = dirname(fileURLToPath(import.meta.url));
const target = join(here, '..', 'public', 'games', 'official');
const assets = JSON.parse(await readFile(join(here, 'game-assets.json'), 'utf8'));
const CDN = 'https://shared.akamai.steamstatic.com/store_item_assets/';

/** Steam change l'adresse de ses visuels à chaque mise à jour : on demande les adresses du jour. */
async function steamPaths() {
  const ids = [...new Set(assets.filter((a) => a.steam).map((a) => a.steam))].map((appid) => ({ appid }));
  const query = { ids, context: { country_code: 'FR', language: 'french' }, data_request: { include_assets: true } };
  const url = 'https://api.steampowered.com/IStoreBrowseService/GetItems/v1?input_json=' + encodeURIComponent(JSON.stringify(query));
  const items = (await (await fetch(url, { signal: AbortSignal.timeout(15000) })).json()).response.store_items;
  return new Map(items.map((i) => [i.appid, i.assets]));
}

const steam = await steamPaths().catch(() => new Map());

function address(a) {
  if (a.url) return a.url;
  if (a.asset.includes('.')) return `${CDN}steam/apps/${a.steam}/${a.asset}`;
  const paths = steam.get(a.steam);
  for (const name of a.asset.split('|')) {
    if (paths?.[name]) return CDN + paths.asset_url_format.replace('${FILENAME}', paths[name]);
  }
  throw new Error('adresse Steam inconnue');
}

/** Fonds et bannières : 1600 px suffisent ; le reste s'affiche en vignette. */
function optimise(a, data) {
  if (a.file.endsWith('.svg')) return data;
  const width = /(banner|background)\.webp$/.test(a.file) ? 1600 : 640;
  const image = a.file.endsWith('/logo.webp') ? sharp(data).trim() : sharp(data);
  return image.resize({ width, withoutEnlargement: true }).webp({ quality: 80 }).toBuffer();
}

async function download(a) {
  const file = join(target, a.file);
  if (existsSync(file)) return true;
  for (let attempt = 1; ; attempt++) {
    try {
      const res = await fetch(address(a), { signal: AbortSignal.timeout(30000) });
      if (!res.ok || !(res.headers.get('content-type') ?? '').startsWith('image/')) throw new Error(`réponse ${res.status}`);
      await mkdir(dirname(file), { recursive: true });
      await writeFile(file, await optimise(a, Buffer.from(await res.arrayBuffer())));
      return true;
    } catch (e) {
      if (attempt === 3) { console.warn(`  ${a.file} : ${e.message}`); return false; }
    }
  }
}

const queue = [...assets];
let ok = 0;
await Promise.all(Array.from({ length: 8 }, async () => {
  for (let a; (a = queue.shift()); ) if (await download(a)) ok++;
}));
console.log(`Visuels officiels : ${ok}/${assets.length}`);
