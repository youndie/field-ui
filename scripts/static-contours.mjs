// B-06: the static sheets' traced contours read as numbers.
//
// Every polyline path of the static artboards (`M x y L x y … Z`, absolute — the traced contours; icons and
// other drawn strokes use relative commands and arcs and are counted apart) is fitted to the primitive it
// outlines: a rounded rectangle with a uniform radius, which covers rectangles, capsules, circles and lines.
// The fit is the bounding box and the radius that minimises the largest distance of a vertex from the
// rounded rectangle's outline; the residual is that distance. A path within 0.15 dp of its fit is a primitive
// the kit draws exactly; the rest are printed with where they stand, to be named.
//
//   node scripts/static-contours.mjs            the table, and every path that is not a primitive
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const canvas = path.join(root, 'reference', 'design-system', 'canvas');
const board = JSON.parse(fs.readFileSync(path.join(canvas, 'canvas.json'), 'utf8')).boards;
const STATIC = Object.keys(board).filter((f) => board[f].page === 'r2' || board[f].page === 'r4').sort();
const TOLERANCE = 0.15;

function sdf(x, y, b, r) {
  const cx = (b.x0 + b.x1) / 2, cy = (b.y0 + b.y1) / 2, hw = (b.x1 - b.x0) / 2 - r, hh = (b.y1 - b.y0) / 2 - r;
  const qx = Math.abs(x - cx) - hw, qy = Math.abs(y - cy) - hh;
  const ax = Math.max(qx, 0), ay = Math.max(qy, 0);
  return Math.hypot(ax, ay) + Math.min(Math.max(qx, qy), 0) - r;
}

function fit(pts) {
  const b = { x0: Infinity, y0: Infinity, x1: -Infinity, y1: -Infinity };
  for (const [x, y] of pts) { b.x0 = Math.min(b.x0, x); b.y0 = Math.min(b.y0, y); b.x1 = Math.max(b.x1, x); b.y1 = Math.max(b.y1, y); }
  const rmax = Math.min(b.x1 - b.x0, b.y1 - b.y0) / 2;
  let best = { r: 0, res: Infinity };
  for (let r = 0; r <= rmax + 1e-9; r += 0.05) {
    let res = 0;
    for (const [x, y] of pts) res = Math.max(res, Math.abs(sdf(x, y, b, Math.min(r, rmax))));
    if (res < best.res - 1e-12) best = { r: Math.min(r, rmax), res };
  }
  const w = b.x1 - b.x0, h = b.y1 - b.y0;
  const kind = Math.min(w, h) <= 2.01 ? 'line' : Math.abs(w - h) < 0.3 && best.r >= w / 2 - 0.3 ? 'circle' : best.r >= Math.min(w, h) / 2 - 0.3 ? 'capsule' : 'rect';
  return { ...b, w, h, ...best, kind };
}

const rows = [];
const odd = [];
const radii = new Map();
for (const file of STATIC) {
  const html = fs.readFileSync(path.join(canvas, file), 'utf8');
  const ds = [...html.matchAll(/<path d="([^"]*)"/g)].map((m) => m[1]);
  let poly = 0, other = 0, fitted = 0, worst = 0;
  for (const d of ds) {
    if (!/^M[-\d. ]+L[-\d. ]+Z$/.test(d.trim())) { other++; continue; }
    poly++;
    const nums = d.replace(/[MLZ]/g, ' ').trim().split(/\s+/).map(Number);
    const pts = [];
    for (let i = 0; i + 1 < nums.length; i += 2) pts.push([nums[i], nums[i + 1]]);
    const f = fit(pts);
    if (f.res <= TOLERANCE) {
      fitted++;
      worst = Math.max(worst, f.res);
      const key = `${f.kind} r ${f.r.toFixed(2)}`;
      radii.set(key, (radii.get(key) || 0) + 1);
    } else odd.push({ file, ...f, n: pts.length });
  }
  rows.push({ file, poly, other, fitted, worst });
}
console.log('| Artboard | traced contours | fitted within 0.15 dp | worst fitted residual | other paths (icons, strokes) |');
console.log('|---|---|---|---|---|');
for (const r of rows) console.log(`| ${r.file.replace('.dc.html', '')} | ${r.poly} | ${r.fitted} | ${r.worst.toFixed(3)} | ${r.other} |`);
const sum = (k) => rows.reduce((a, r) => a + r[k], 0);
console.log(`| **all** | ${sum('poly')} | ${sum('fitted')} | ${Math.max(...rows.map((r) => r.worst)).toFixed(3)} | ${sum('other')} |`);
console.log('\nFitted primitives by kind and radius:');
for (const [k, n] of [...radii].sort((a, b) => b[1] - a[1])) console.log(`  ${k}: ${n}`);
console.log(`\nNot primitives (${odd.length}):`);
for (const o of odd) console.log(`  ${o.file.replace('.dc.html', '')}: box ${o.x0}..${o.x1} × ${o.y0}..${o.y1} (${o.w.toFixed(2)} × ${o.h.toFixed(2)}), best r ${o.r.toFixed(2)}, residual ${o.res.toFixed(2)}, ${o.n} vertices`);
