# Car model build

Builds the 3D cars shown in the car panel: the built-in **Tesla Model 3** (`app/src/main/assets/models/tesla.glb`,
`tesla.mjs`) and the downloadable cars (`build/`, see *Downloadable cars* below). Only needed to change a model;
the app uses the committed `.glb` and doesn't need this to build.

## Built-in car: Tesla Model 3

"Tesla Model 3 (Realistic Graphics)" by ChoochooLi,
<https://sketchfab.com/3d-models/tesla-model-3-realistic-graphics-4cf4fa457fbe4f32808348d7b8a13939>,
licensed CC BY 4.0 (see `licenses/Tesla-Model-3-3D-model-CC-BY-4.0.txt`). Download the **glTF binary (.glb)**
version into `input/` as `tesla_model_3.glb`, then `npm run build` (or `node tesla.mjs`). Like the Corolla's script it
keeps the model's own wheels and lamps: each axle's wheel parts are cut into four `rim` and `tyre` parts, the download's
named lamp materials become `headlight`, `foglight` and `taillight`, the cabin is simplified hardest, and it ends with
`studio.mjs`. The output is byte-for-byte the same for the same input. Its photo:
`blender -b --python thumbnail.py -- <abs path>/tesla.glb <abs path>/app/src/main/assets/models/tesla.webp`
(give Blender absolute paths). After a change, run `node outline.mjs ../../app/src/main/assets/models/tesla.glb` and
paste the output into `CarFraming.OUTLINE`.

## Downloadable car: Toyota Avanza (`process.mjs`)

"2015 Toyota Avanza G 1.3" by Raysh,
<https://sketchfab.com/3d-models/2015-toyota-avanza-g-13-711adccbd846427b9dbca71e27fee50b>,
licensed CC BY 4.0 (see `licenses/Avanza-3D-model-CC-BY-4.0.txt`). Download the **glTF binary (.glb)** version
and put it in `input/` as `2015_toyota_avanza_g_1.3.glb`. The `input/` folder isn't committed.

The wheels are "Volk Racing CE28 Rims" by MrDogeSuper,
<https://sketchfab.com/3d-models/volk-racing-ce28-rims-a24d5298b8cc44a3aae37fe2864ae2b5>,
licensed CC BY 4.0 (see `licenses/CE28-wheel-3D-model-CC-BY-4.0.txt`). Download its **glTF binary (.glb)** version
into `input/` too, as `volk_racing_ce28_rims.glb`.

The tyres come from "Car wheels and tire" by Márcio Meireles,
<https://sketchfab.com/3d-models/car-wheels-and-tire-ad9408b064944521975c9934cf184408>,
licensed CC BY 4.0 (see `licenses/Tyre-3D-model-CC-BY-4.0.txt`). Download its **glTF binary (.glb)** version
into `input/` as `car_wheels_and_tire.glb`.

## Build

Needs Node.js 20 or newer.

```sh
cd tools/car-model
npm install
npm run build:avanza   # or: node process.mjs [input.glb] [output.glb] [ratio]
```

It writes `build/avanza.glb` (`npm run build:avanza`). With the same input and these pinned versions the
output is byte-for-byte the published file, so `git status` shows no change unless something really changed.

## What it does

`process.mjs` builds the model (its steps 4–7 are in `studio.mjs`); `floor.mjs` draws the floor textures; `outline.mjs` prints the outline
points for `CarFraming.kt`. `process.mjs`, in order:

1. **Paint.** The body paint material (`Material.069` in the download) is renamed `paint` and gets a clear
   coat; the app recolours it at runtime (Settings → Display → Car → Paint colour). The brakes get their own
   materials (`BRAKES`): `brake_disc` dark silver metal, `caliper` medium dark red.
2. **Size and place.** Scaled to 4.7 m long (the Tesla UI prototype's car size, so its camera values fit),
   wheels on the floor (y = 0), centred, front facing +Z.
3. **Smooth body.** The paint's own normals ripple, which the glossy clear coat shows as dents, so its
   corners are welded and smooth normals recomputed. The download's body is also crumpled on both rear
   quarter panels just above the wheel arch; those spots (`DENTS`, in metres) are smoothed before the normals
   are computed, leaving the panel gaps and the arch lip in place.
   **Rear bumper**, to match the facelifted Avanza: the openings of the download's rectangular reflectors are
   closed and blended into the bumper, and each bumper corner gets a round, flat-bottomed pocket (`POCKETS`):
   the area is split into smaller triangles that follow the surface's curve, then pressed in.
4. **Lighter geometry.** Every part except the paint is simplified (`ratio`, default 0.4). The paint keeps
   all its triangles: simplifying it bends the large panels.
5. **Wheels.** The stock rims and their centre caps are removed, and a CE28 rim (material `rim`, light matte silver) is
   fitted at each corner: same centre and diameter as the stock rim, outer face flush. The stock tyres are
   replaced too, by the low-poly tyre of "Car wheels and tire" (material `tyre`): its radius is remapped to run
   from the rim to the stock tyre's outside, its width matched, and its textures scaled down to 512 pixels
   (`TYRE_TEX`); its roughness map (0.1, mirror-like) is dropped for matte rubber (roughness 0.85).
   Then the body is lowered `LOWER` (3 cm) over its wheels: everything but the rims, tyres and brakes moves down. Brake discs and calipers stay.
6. **Lamps.** Parts get their own materials so the app can light them with the headlights:
   `headlight`, `foglight`, `taillight` (only the high brake light and the round lamps in the rear clusters)
   and `taillight_off` (the rest of the red plastic, never lit). These are found by position, in metres.
   The rectangular bumper reflectors are cut out, and a round red reflector (9 cm, `taillight_off`, so it never
   lights up) sits in each bumper pocket.
7. **Reflection.** A lighter, mirrored copy of the opaque parts under the floor (`mirror`).
8. **Floors.** Three unlit, blended floor squares with generated textures (`floor.mjs`): `floor_dark` (night
   satin floor with soft shadow), `floor_light` (day) and `floor_beams` (headlight beams, shown only with the
   lights on).
9. **Lane lines.** Two bright blue dashed strips either side of the car (a 3.5 m lane), from 5 m behind it to
   45 m ahead (`lanes`). The dash texture (`floor.mjs`, one 6 m dash and gap) repeats along the strip and has a
   texture transform; the fade at both ends is in the vertex colours. The app shows them in the driving view and
   slides the dashes with the distance driven (`slideLanes` in `Car3d.kt`, which also has the dash length).
10. **Route path material.** A tiny strip named `route_path` that is never shown: the app takes its material
    (unlit, blended, a soft-edged see-through blue texture) and draws Tesla's route band with it, shaped like the
    route ahead each frame (`buildPath` in `Car3d.kt`, shape from `RoadPath.kt`).

The app looks these parts up by name (`paint`, `headlight`, `foglight`, `taillight`, `mirror`, `floor_dark`,
`floor_light`, `floor_beams`, `lanes`, `route_path`, and the `rim` / `tyre` nodes it turns while driving; see
`ui/home/Car3d.kt`), so keep the names when changing the script.

## After changing the model

- `ui/home/CarFraming.kt` holds the car's outline points (`OUTLINE`, used to fit the car on screen while it
  is orbited). If the car's shape or size changes, run `node outline.mjs` and paste its output into `OUTLINE`.
- Run the app's tests (`./gradlew verifyPaparazziDebug`) and check the car in both views on a device.

## Downloadable cars (Settings → Car → Car Models)

Other cars aren't in the app: they are files on the repository's **`cars`** release (separate from `latest`, which CI
replaces on every merge), listed in its `cars.json`. The app shows each as a card with its photo; a car is downloaded
once (checked against its size and SHA-256), then works offline. A car keeps everything the Avanza has: the same part
and material names (`paint`, `headlight`, `foglight`, `taillight`, `rim`, `tyre` nodes, ...) and the same studio parts.

- `studio.mjs` adds the parts every car shares (reflection, floors, lane lines, route path material); `process.mjs`
  (the Avanza) and each car's own script end with it.
- One script per car finds its paint, wheels and lamps, which every download names and places differently.
  `corolla.mjs` builds `build/corolla.glb` from "Toyota Corolla" by Nieve5677 (niev),
  <https://sketchfab.com/3d-models/toyota-corolla-723da379600d4fb9a3e9687e99ca68d5>, CC BY 4.0
  (`licenses/Corolla-3D-model-CC-BY-4.0.txt`): download its **glTF binary (.glb)** into `input/` as
  `toyota_corolla.glb`. It keeps the model's own wheels: each rim (with its centre cap) and tyre is cut out as its own
  part, every part's placement is baked into its vertices so each wheel turns about its own axle, and the lamps are
  found by position.
- `civic.mjs` builds `build/civic.glb` from "Honda Civic 2022 (Free Download)" by Ricy,
  <https://sketchfab.com/3d-models/honda-civic-2022-free-download-d5ca29a5d2f341b691118ffb5560b19b>, CC BY 4.0
  (`licenses/Civic-3D-model-CC-BY-4.0.txt`): download its **glTF binary (.glb)** into `input/` as
  `honda_civic_2022.glb`. Its materials are specular-glossiness, so they are converted to metal-roughness first
  (and its all-zero vertex colours dropped). It keeps the model's own wheels: each corner's rim parts (barrel,
  spokes, bolts, centre badge) join into one `rim`, its tyre is the `tyre`; the lamps are found by part name. The car
  has no fog lights, so it has no `foglight` (the app skips a missing lamp).
- `thumbnail.py` renders a car's catalog photo (raised 3/4 front view, white paint, transparent background) with
  Blender, headless: `blender -b --python thumbnail.py -- build/corolla.glb build/corolla.webp`. The Avanza's is in
  the app (`app/src/main/assets/models/avanza.webp`).
- `catalog.mjs` writes `build/cars.json` (name, file, photo, size, SHA-256, credits and the outline the app frames the
  car with). Add a new car to its `CARS` list.

To add or update a car: build it, render its photo, download the release's current `cars.json` into `build/` (its
`pictures`, made by the app's Car pictures wizard, are kept), run `node catalog.mjs`, then upload `cars.json`, the `.glb` and
the `.webp` to the `cars` release (replacing the old files). A rebuilt car gets a new checksum, so the app offers it as
an update. Credit the model in `catalog.mjs` (shown in the app), the README and `licenses/`.
