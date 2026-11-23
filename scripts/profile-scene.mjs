// B-111: a CPU profile of one bench scene in headless Chrome at a phone's viewport, self time by function.
//   node scripts/profile-scene.mjs <dist dir> <scene> <seconds> <out.json> [--scroll]
// The development wasm build keeps function names; the production one strips them.
import { spawn } from 'node:child_process';
import { existsSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { createServer } from 'node:http';
import { tmpdir } from 'node:os';
import { extname, join } from 'node:path';
import { setTimeout as sleep } from 'node:timers/promises';

const [dist, scene, seconds = '6', out] = process.argv.slice(2);
const scroll = process.argv.includes('--scroll');
const types = { '.html': 'text/html', '.js': 'text/javascript', '.mjs': 'text/javascript', '.wasm': 'application/wasm' };
const server = createServer((req, res) => {
  const p = new URL(req.url, 'http://x').pathname;
  const f = join(dist, p === '/' ? 'index.html' : p);
  if (!existsSync(f)) { res.writeHead(404); return res.end(); }
  res.writeHead(200, { 'Content-Type': types[extname(f)] ?? 'application/octet-stream' });
  res.end(readFileSync(f));
});
await new Promise((ok) => server.listen(0, '127.0.0.1', ok));
const port0 = server.address().port;
const profile = mkdtempSync(join(tmpdir(), 'field-prof-'));
const proc = spawn('/Applications/Google Chrome.app/Contents/MacOS/Google Chrome',
  ['--headless=new', '--remote-debugging-port=0', `--user-data-dir=${profile}`, '--enable-gpu', '--use-angle=metal', 'about:blank'], { stdio: 'ignore' });
const reap = () => { try { proc.kill('SIGKILL'); } catch {} try { rmSync(profile, { recursive: true, force: true }); } catch {} server.close(); };
process.once('exit', reap);
const pf = join(profile, 'DevToolsActivePort');
for (let i = 0; i < 100 && !existsSync(pf); i++) await sleep(100);
const [port, path] = readFileSync(pf, 'utf8').trim().split('\n');
const ws = new WebSocket(`ws://127.0.0.1:${port}${path}`);
await new Promise((ok) => (ws.onopen = ok));
let id = 0; const pend = new Map();
ws.onmessage = (e) => { const m = JSON.parse(e.data); if (m.id && pend.has(m.id)) { pend.get(m.id)(m.result ?? m.error); pend.delete(m.id); } };
const send = (method, params = {}, sessionId) => new Promise((ok) => { const i = ++id; pend.set(i, ok); ws.send(JSON.stringify({ id: i, method, params, sessionId })); });
const { targetId } = await send('Target.createTarget', { url: 'about:blank' });
const { sessionId } = await send('Target.attachToTarget', { targetId, flatten: true });
const s = (m, p) => send(m, p, sessionId);
await s('Emulation.setDeviceMetricsOverride', { width: 412, height: 915, deviceScaleFactor: 2.625, mobile: true });
await s('Emulation.setTouchEmulationEnabled', { enabled: true, maxTouchPoints: 5 });
await s('Page.enable');
await s('Profiler.enable');
await s('Page.navigate', { url: `http://127.0.0.1:${port0}/?show=${scene}` });
await sleep(8000);
await s('Profiler.setSamplingInterval', { interval: 200 });
await s('Profiler.start');
const t0 = Date.now();
if (scroll) {
  // A finger up and down the page, as the bench's KitScroll does.
  while (Date.now() - t0 < Number(seconds) * 1000) {
    const x = 200; let y = 700;
    await s('Input.dispatchTouchEvent', { type: 'touchStart', touchPoints: [{ x, y }] });
    for (let k = 0; k < 30; k++) { y -= 15; await s('Input.dispatchTouchEvent', { type: 'touchMove', touchPoints: [{ x, y }] }); await sleep(16); }
    await s('Input.dispatchTouchEvent', { type: 'touchEnd', touchPoints: [] });
    await sleep(100);
    y = 250;
    await s('Input.dispatchTouchEvent', { type: 'touchStart', touchPoints: [{ x, y }] });
    for (let k = 0; k < 30; k++) { y += 15; await s('Input.dispatchTouchEvent', { type: 'touchMove', touchPoints: [{ x, y }] }); await sleep(16); }
    await s('Input.dispatchTouchEvent', { type: 'touchEnd', touchPoints: [] });
    await sleep(100);
  }
} else {
  await sleep(Number(seconds) * 1000);
}
const { profile: prof } = await s('Profiler.stop');
writeFileSync(out, JSON.stringify(prof));
// Self time by function name, and total (inclusive) by name.
const byId = new Map(prof.nodes.map((n) => [n.id, n]));
const parent = new Map(); for (const n of prof.nodes) for (const c of n.children ?? []) parent.set(c, n.id);
const self = new Map(); const counts = new Map();
const dt = prof.timeDeltas; let total = 0;
for (let i = 0; i < prof.samples.length; i++) {
  const d = (dt[i + 1] ?? 0) / 1000; total += d;
  const n = byId.get(prof.samples[i]);
  const name = n.callFrame.functionName || `(${n.callFrame.url.split('/').pop() || 'anon'})`;
  self.set(name, (self.get(name) ?? 0) + d);
  const seen = new Set(); let cur = n.id;
  while (cur != null) { const nm = byId.get(cur).callFrame.functionName || '(anon)'; if (!seen.has(nm)) { seen.add(nm); counts.set(nm, (counts.get(nm) ?? 0) + d); } cur = parent.get(cur); }
}
const top = (m, k) => [...m].sort((a, b) => b[1] - a[1]).slice(0, k).map(([n, ms]) => `${(100 * ms / total).toFixed(1).padStart(5)} %  ${ms.toFixed(0).padStart(6)} ms  ${n}`);
console.log(`${scene}${scroll ? ' scrolled' : ''}: ${total.toFixed(0)} ms sampled over ${seconds} s`);
console.log('--- self'); console.log(top(self, 30).join('\n'));
console.log('--- inclusive'); console.log(top(counts, 45).join('\n'));
process.exit(0);
