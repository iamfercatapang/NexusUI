import { NodeIO, getBounds, PropertyType } from '@gltf-transform/core';
import { ALL_EXTENSIONS, KHRMaterialsClearcoat } from '@gltf-transform/extensions';
import { dedup, weld, simplifyPrimitive, prune, flatten, transformMesh, compactPrimitive } from '@gltf-transform/functions';
import { MeshoptSimplifier } from 'meshoptimizer';
import { addStudio } from './studio.mjs';
import { fileURLToPath } from 'node:url';
import { dirname, resolve } from 'node:path';
import { mkdirSync } from 'node:fs';

// Builds the downloadable Honda Civic (build/civic.glb) from the Sketchfab download. See README.md.
//   node civic.mjs [input.glb] [output.glb] [ratio]
// ratio: share of triangles kept for the parts other than the body paint and the glass (default 0.4).
const here = dirname(fileURLToPath(import.meta.url));
const [, , inp = resolve(here, 'input/honda_civic_2022.glb'), out = resolve(here, 'build/civic.glb'), ratioArg] = process.argv;
mkdirSync(dirname(out), { recursive: true });
const io = new NodeIO().registerExtensions(ALL_EXTENSIONS);
const doc = await io.read(inp);
const root = doc.getRoot();
const scene = root.listScenes()[0];
const mat = (name) => {
  const m = root.listMaterials().find((x) => x.getName() === name);
  if (!m) throw new Error('material not found: ' + name);
  return m;
};

// 1. Materials. The download's are specular-glossiness (KHR_materials_pbrSpecularGlossiness), which the app's
// renderer doesn't read: each becomes metal-roughness. A part whose colour is all in its specular (a dark diffuse
// under a bright specular: chrome, mirrors) turns metal with that colour; the rest keep their diffuse colour.
const SG = 'KHR_materials_pbrSpecularGlossiness';
for (const m of root.listMaterials()) {
  const sg = m.getExtension(SG); if (!sg) continue;
  const d = sg.getDiffuseFactor(), s = sg.getSpecularFactor(), g = sg.getGlossinessFactor();
  const metal = Math.max(...s) > 0.5 && Math.max(d[0], d[1], d[2]) < 0.25;
  m.setBaseColorFactor(metal ? [s[0], s[1], s[2], d[3]] : d).setMetallicFactor(metal ? 1 : 0)
    .setRoughnessFactor(Math.max(0.05, 1 - g));
  const tex = sg.getDiffuseTexture();
  if (tex) {
    m.setBaseColorTexture(tex);
    m.getBaseColorTextureInfo().copy(sg.getDiffuseTextureInfo());
  }
  m.setExtension(SG, null);
}
root.listExtensionsUsed().find((e) => e.extensionName === SG)?.dispose();
// The body, the rims and a few trim parts carry vertex colours that are all zero (black, see-through), which some
// renderers multiply into the colour: they go.
for (const mesh of root.listMeshes()) for (const p of mesh.listPrimitives()) {
  const c = p.getAttribute('COLOR_0');
  if (c) { p.setAttribute('COLOR_0', null); if (!c.listParents().some((x) => x.propertyType === 'Primitive')) c.dispose(); }
}
// The lamps glow in the download (the light bar in front, the tail lights): none glows until the app lights it.
for (const m of root.listMaterials()) m.setEmissiveFactor([0, 0, 0]);

// Body paint: stable name and a clear coat, so the app can recolour it like real car paint. Its door mirror caps,
// door handles and fuel cap share it.
const paint = mat('Carpaint_Flakes_Blue');
paint.setName('paint').setBaseColorFactor([0.9, 0.9, 0.9, 1]).setMetallicFactor(0.1).setRoughnessFactor(0.2);
const cc = doc.createExtension(KHRMaterialsClearcoat);
paint.setExtension('KHR_materials_clearcoat', cc.createClearcoat().setClearcoatFactor(1).setClearcoatRoughnessFactor(0.03));
// The windows: tinted, and matte enough (roughness 0.6, like the other cars' glass) that the studio's light panels
// don't show in them as bright white smears.
const glass = mat('Glass_Clear_Distorted2');
glass.setBaseColorFactor([0, 0, 0, 0.75]).setMetallicFactor(0).setRoughnessFactor(0.6);
// The headlight and tail-light covers: clear and glossy (the download's headlight cover is a dark smoke).
mat('Material_85').setBaseColorFactor([1, 1, 1, 0.12]).setMetallicFactor(0).setRoughnessFactor(0.05);
mat('rea_light_glass').setBaseColorFactor([0.8, 0.05, 0.04, 0.12]).setMetallicFactor(0).setRoughnessFactor(0.05);
// The front turn signals (white in the conversion) amber, the exhaust tips brushed metal, the brake discs dark
// metal (the download's disc texture and its near-matte finish are dropped).
mat('Aluminium_Yellow_Anodized').setBaseColorFactor([1, 0.45, 0.04, 1]).setRoughnessFactor(0.3);
mat('Aluminium_Clean').setBaseColorFactor([0.75, 0.75, 0.75, 1]).setMetallicFactor(1).setRoughnessFactor(0.3);
const disc = mat('Material_103').setName('brake_disc');
disc.setBaseColorTexture(null).setBaseColorFactor([0.45, 0.45, 0.46, 1]).setMetallicFactor(1).setRoughnessFactor(0.45);

// 2. The same size as the other cars (4.7 m long, so the app's camera fits every car alike), wheels on the floor
// (y = 0), centred. The download already faces +Z. Then every part's placement is baked into its vertices: positions
// below are in metres in this frame, and each wheel turns about its own axle.
const b0 = getBounds(scene);
const k = 4.7 / (b0.max[2] - b0.min[2]);
const wrap = doc.createNode('civic');
for (const n of scene.listChildren()) { scene.removeChild(n); wrap.addChild(n); }
scene.addChild(wrap);
wrap.setScale([k, k, k]);
let b = getBounds(scene);
wrap.setTranslation([-(b.min[0] + b.max[0]) / 2, -b.min[1], -(b.min[2] + b.max[2]) / 2]);
await doc.transform(flatten());
for (const n of scene.listChildren()) {
  const mesh = n.getMesh(); if (!mesh) continue;
  transformMesh(mesh, n.getWorldMatrix());
  n.setTranslation([0, 0, 0]).setRotation([0, 0, 0, 1]).setScale([1, 1, 1]);
}
// The door mirrors' parts (mirror_*, mirrora_*, mirrorb_*) are renamed door_mirror*: the reflection's parts are
// mirror_*, and thumbnail.py leaves out everything named mirror*.
for (const n of scene.listChildren()) if (/^mirror/.test(n.getName())) n.setName('door_' + n.getName());

// 3. Wheels: the app spins every node named rim or tyre about its x axis (through the middle of its box) and steers
// the front ones. Each corner of the download has its tyre (newtire*) and, as separate parts, the rim's barrel, its
// spokes, its wheel bolts and the H badge on its centre cap: these join into one rim per corner. The brake disc and
// caliper behind them stay put.
const tyreMat = doc.createMaterial('tyre').setBaseColorFactor([0.035, 0.035, 0.035, 1]).setMetallicFactor(0).setRoughnessFactor(0.85);
const rimMat = doc.createMaterial('rim').setBaseColorFactor([0.8, 0.8, 0.81, 1]).setMetallicFactor(1).setRoughnessFactor(0.35);
const RIM_PART = /^(rim|spokes|screws|logo)\d*_/;
const tyreNodes = scene.listChildren().filter((n) => /^newtire\d*_/.test(n.getName()));
if (tyreNodes.length !== 4) throw new Error('expected 4 tyres, found ' + tyreNodes.length);
for (const tn of tyreNodes) {
  const tb = getBounds(tn);
  const inside = (bb) => [0, 1, 2].every((j) => bb.min[j] >= tb.min[j] - 0.01 && bb.max[j] <= tb.max[j] + 0.01);
  const rimMesh = doc.createMesh('rim');
  for (const n of scene.listChildren()) {
    if (!RIM_PART.test(n.getName()) || !n.getMesh() || !inside(getBounds(n))) continue;
    for (const p of n.getMesh().listPrimitives()) {
      n.getMesh().removePrimitive(p);
      // The barrel and spokes take the rim's light silver; the bolts and the badge keep their own colours.
      if (p.getMaterial()?.getName() === 'Carpaint_Simple_Onyx') p.setMaterial(rimMat);
      rimMesh.addPrimitive(p);
    }
    n.dispose();
  }
  if (rimMesh.listPrimitives().length < 3) throw new Error('rim parts missing at tyre ' + tn.getName());
  scene.addChild(doc.createNode('rim').setMesh(rimMesh));
  tn.setName('tyre');
  tn.getMesh().setName('tyre');
  for (const p of tn.getMesh().listPrimitives()) p.setMaterial(tyreMat);
  const c = [0, 1, 2].map((j) => (tb.min[j] + tb.max[j]) / 2);
  console.log('wheel at', c.map((v) => v.toFixed(3)).join(', '), 'diameter', (tb.max[1] - tb.min[1]).toFixed(3), 'm');
}

// 4. Lamps get their own materials, so the app can light them when the head unit says the lights are on: the light
// bar and the chrome reflectors in the headlights, and in the tail lights the light strip and the lamps along it (the
// dark red housing and the reflectors low in the rear bumper stay unlit). The car has no fog lights.
// Each lamp is one material (the app lights the material of that name), made from the download's lamp material.
const LAMPS = {
  headlight: { from: 'Glass_Mirror0', parts: /^(lightbar|inlights)_/ },
  taillight: { from: 'rear_lights', parts: /^(shinetail|rearsidelights)_/ },
};
for (const [name, l] of Object.entries(LAMPS)) {
  const lamp = mat(l.from).clone().setName(name);
  let n = 0;
  for (const node of scene.listChildren()) {
    if (!l.parts.test(node.getName())) continue;
    for (const p of node.getMesh().listPrimitives()) { p.setMaterial(lamp); n++; }
  }
  if (!n) throw new Error('no ' + name + ' found');
  console.log(name + ':', n, 'parts');
}
for (const m of root.listMaterials()) if (!m.listParents().some((p) => p.propertyType === 'Primitive')) m.dispose();

// 5. Lighter geometry for head units (the reflection draws the car a second time). The body paint and the glass keep
// every triangle: thinned out, the glossy panels dent and the long window edges turn wavy. The tyres, whose tread
// is finely modelled, keep less.
const RATIO = Number(ratioArg ?? 0.4), TYRE_RATIO = 0.25;
await doc.transform(dedup({ propertyTypes: [PropertyType.ACCESSOR] }), weld());
await MeshoptSimplifier.ready;
for (const mesh of root.listMeshes()) for (const prim of mesh.listPrimitives()) {
  const m = prim.getMaterial();
  if (m === paint || m === glass) continue;
  simplifyPrimitive(prim, { simplifier: MeshoptSimplifier, ratio: m === tyreMat ? TYRE_RATIO : RATIO, error: 0.001 });
}

// Parts left empty go (an empty part has no bounds, which some readers refuse), and each part keeps only its own
// vertices, so a wheel's bounds (which the app turns it about) are its own.
for (const mesh of root.listMeshes()) for (const p of mesh.listPrimitives()) if (!p.getIndices()?.getCount()) p.dispose();
for (const n of scene.listChildren()) if (n.getMesh() && !n.getMesh().listPrimitives().length) n.dispose();
for (const mesh of root.listMeshes()) for (const p of mesh.listPrimitives()) compactPrimitive(p);
await doc.transform(prune());
b = getBounds(scene);

// 6.-9. Reflection, studio floors, lane lines and the route path material (studio.mjs).
await addStudio(doc);

let tris = 0;
for (const n of scene.listChildren()) n.traverse((c) => {
  for (const p of c.getMesh()?.listPrimitives() ?? []) tris += (p.getIndices()?.getCount() ?? 0) / 3;
});
await io.write(out, doc);
console.log('car bounds', b.min.map((x) => x.toFixed(3)), b.max.map((x) => x.toFixed(3)), 'drawn tris incl. mirror', tris, 'materials', root.listMaterials().length);
