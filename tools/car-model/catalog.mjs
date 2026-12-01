// Writes build/cars.json, the list of downloadable cars the app reads from the repository's "cars" release
// (CarCatalog.kt): for each built car its name, file, photo, size, SHA-256, credits and outline. Run it after building
// the cars and rendering their photos, then upload cars.json, the .glb and the .webp files to the "cars" release.
// See README.md.
//   node catalog.mjs
import { createHash } from 'node:crypto';
import { existsSync, readFileSync, writeFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { dirname, resolve } from 'node:path';
import { outlinePoints } from './outline.mjs';

const here = dirname(fileURLToPath(import.meta.url));

/** The downloadable cars (the Tesla Model 3 is built into the app). id: a-z, 0-9, - and _; file: in build/. */
export const CARS = [
  {
    id: 'avanza',
    name: 'Toyota Avanza',
    file: 'avanza.glb',
    credits: '"2015 Toyota Avanza G 1.3" by Raysh, wheels "Volk Racing CE28 Rims" by MrDogeSuper and tyres from "Car wheels and tire" by Márcio Meireles, all on Sketchfab, licensed CC BY 4.0, simplified and recoloured for this app.',
  },
  {
    id: 'corolla',
    name: 'Toyota Corolla',
    file: 'corolla.glb',
    credits: '"Toyota Corolla" by Nieve5677 (niev) on Sketchfab, licensed CC BY 4.0, simplified and recoloured for this app, with its lamps and wheels made separate parts.',
  },
  {
    id: 'civic',
    name: 'Honda Civic',
    file: 'civic.glb',
    credits: '"Honda Civic 2022 (Free Download)" by Ricy on Sketchfab, licensed CC BY 4.0, simplified and recoloured for this app, with its lamps and wheels made separate parts.',
  },
];

const cars = [];
for (const c of CARS) {
  const path = resolve(here, 'build', c.file);
  const bytes = readFileSync(path);
  const outline = (await outlinePoints(path)).flat();
  // Its catalog photo (thumbnail.py), shown on the car's card in Settings: build/<id>.webp.
  const photo = c.id + '.webp';
  if (!existsSync(resolve(here, 'build', photo))) throw new Error('no photo for ' + c.id + ': render build/' + photo + ' with thumbnail.py');
  cars.push({ ...c, photo, bytes: bytes.length, sha256: createHash('sha256').update(bytes).digest('hex'), outline });
  console.log(c.id, bytes.length, 'bytes,', outline.length / 3, 'outline points');
}
// The pictures the app's Car pictures wizard rendered (CarPictures.kt) are listed in the same file: kept from the
// cars.json in build/ (download the release's first), so a new car doesn't drop the others' pictures. The app checks
// each car's pictures against its model's checksum, so a rebuilt car's old pictures show as out of date.
const old = existsSync(resolve(here, 'build/cars.json')) ? JSON.parse(readFileSync(resolve(here, 'build/cars.json'), 'utf8')) : {};
const pictures = old.pictures;
if (pictures) console.log('kept pictures of', Object.keys(pictures).join(', '));
writeFileSync(resolve(here, 'build/cars.json'), JSON.stringify(pictures ? { version: 1, cars, pictures } : { version: 1, cars }, null, 1) + '\n');
console.log('wrote build/cars.json');
