// CDP driver: node drv.mjs <cmd> [args...]; commands chained with "--".
// open <url> <w> <h> <mobile:0|1> | shot <file> | tap <x> <y> | mtap <x> <y> | drag <x1> <y1> <x2> <y2> [steps] [touch|mouse]
// | wait <ms> | eval <js> | wheel <x> <y> <dy> | key <key> | cpu <rate>
const port = 9333;
const list = await (await fetch(`http://127.0.0.1:${port}/json`)).json();
let page = list.find(t => t.type === 'page');
const ws = new WebSocket(page.webSocketDebuggerUrl);
await new Promise(r => ws.onopen = r);
let id = 0; const pend = new Map();
ws.onmessage = m => { const d = JSON.parse(m.data); if (d.id && pend.has(d.id)) { pend.get(d.id)(d); pend.delete(d.id); } };
const send = (method, params = {}) => new Promise(r => { const i = ++id; pend.set(i, r); ws.send(JSON.stringify({ id: i, method, params })); });
const sleep = ms => new Promise(r => setTimeout(r, ms));
const fs = await import('node:fs');
const args = process.argv.slice(2); const cmds = []; let cur = [];
for (const a of args) { if (a === '--') { cmds.push(cur); cur = []; } else cur.push(a); } if (cur.length) cmds.push(cur);
let touchMode = true;
for (const [c, ...a] of cmds) {
  if (c === 'open') {
    const [url, w, h, mob] = [a[0], +a[1], +a[2], a[3] === '1'];
    touchMode = mob;
    await send('Emulation.setDeviceMetricsOverride', { width: w, height: h, deviceScaleFactor: +(a[5] || (mob ? 3 : 1)), mobile: mob });
    await send('Emulation.setTouchEmulationEnabled', { enabled: mob, maxTouchPoints: mob ? 5 : 0 });
    await send('Page.enable'); await send('Runtime.enable');
    await send('Page.addScriptToEvaluateOnNewDocument', { source: `window.__errs=[];addEventListener('error',e=>__errs.push(String(e.message)));addEventListener('unhandledrejection',e=>__errs.push(String(e.reason)));window.__raf={on:false,ctl:0,fr:new Map()};{const o=window.requestAnimationFrame.bind(window);window.requestAnimationFrame=cb=>o(t=>{const s=performance.now();try{cb(t)}finally{if(__raf.ctl>0){const e=performance.now()+__raf.ctl;while(performance.now()<e){}}if(__raf.on){__raf.fr.set(t,(__raf.fr.get(t)||0)+performance.now()-s)}}})}` });
    await send('Page.navigate', { url }); await sleep(500); await send('Page.reload', { ignoreCache: true });
    await sleep(+(a[4] || 6000));
  } else if (c === 'shot') {
    const r = await send('Page.captureScreenshot', { format: 'png' }); fs.writeFileSync(a[0], Buffer.from(r.result.data, 'base64'));
  } else if (c === 'tap') {
    const [x, y] = [+a[0], +a[1]];
    await send('Input.dispatchTouchEvent', { type: 'touchStart', touchPoints: [{ x, y }] }); await sleep(60);
    await send('Input.dispatchTouchEvent', { type: 'touchEnd', touchPoints: [] }); await sleep(400);
  } else if (c === 'mtap') {
    const [x, y] = [+a[0], +a[1]];
    await send('Input.dispatchMouseEvent', { type: 'mouseMoved', x, y });
    await send('Input.dispatchMouseEvent', { type: 'mousePressed', x, y, button: 'left', clickCount: 1 }); await sleep(60);
    await send('Input.dispatchMouseEvent', { type: 'mouseReleased', x, y, button: 'left', clickCount: 1 }); await sleep(400);
  } else if (c === 'drag') {
    const [x1, y1, x2, y2] = a.slice(0, 4).map(Number); const n = +(a[4] || 20); const mode = a[5] || 'touch';
    if (mode === 'touch') {
      await send('Input.dispatchTouchEvent', { type: 'touchStart', touchPoints: [{ x: x1, y: y1 }] });
      for (let i = 1; i <= n; i++) { await sleep(16); await send('Input.dispatchTouchEvent', { type: 'touchMove', touchPoints: [{ x: x1 + (x2 - x1) * i / n, y: y1 + (y2 - y1) * i / n }] }); }
      await sleep(a[6] ? +a[6] : 16); await send('Input.dispatchTouchEvent', { type: 'touchEnd', touchPoints: [] });
    } else {
      await send('Input.dispatchMouseEvent', { type: 'mouseMoved', x: x1, y: y1 });
      await send('Input.dispatchMouseEvent', { type: 'mousePressed', x: x1, y: y1, button: 'left', clickCount: 1 });
      for (let i = 1; i <= n; i++) { await sleep(16); await send('Input.dispatchMouseEvent', { type: 'mouseMoved', x: x1 + (x2 - x1) * i / n, y: y1 + (y2 - y1) * i / n, button: 'left', buttons: 1 }); }
      await send('Input.dispatchMouseEvent', { type: 'mouseReleased', x: x2, y: y2, button: 'left', clickCount: 1 });
    }
    await sleep(800);
  } else if (c === 'wheel') {
    await send('Input.dispatchMouseEvent', { type: 'mouseWheel', x: +a[0], y: +a[1], deltaX: +(a[3] || 0), deltaY: +a[2] }); await sleep(300);
  } else if (c === 'recon') {
    await send('Runtime.evaluate', { expression: '__raf.fr=new Map();__raf.on=true' });
  } else if (c === 'ctl') {
    await send('Runtime.evaluate', { expression: `__raf.ctl=${+a[0]}` });
  } else if (c === 'taps') {
    const [x, y, n, gap] = a.map(Number);
    for (let i = 0; i < n; i++) {
      await send('Input.dispatchTouchEvent', { type: 'touchStart', touchPoints: [{ x, y }] }); await sleep(60);
      await send('Input.dispatchTouchEvent', { type: 'touchEnd', touchPoints: [] }); await sleep(gap);
    }
  } else if (c === 'recoff') {
    const r = await send('Runtime.evaluate', { returnByValue: true, expression: `(()=>{__raf.on=false;const ts=[...__raf.fr.keys()].sort((a,b)=>a-b);const w=ts.map(t=>__raf.fr.get(t)).sort((a,b)=>a-b);const q=p=>w.length?w[Math.min(w.length-1,Math.floor(p*w.length))]:NaN;const iv=ts.slice(1).map((t,i)=>t-ts[i]).sort((a,b)=>a-b);const qi=p=>iv.length?iv[Math.min(iv.length-1,Math.floor(p*iv.length))]:NaN;return {n:w.length,p50:+q(.5).toFixed(3),p95:+q(.95).toFixed(3),max:+(w[w.length-1]||0).toFixed(3),gapP50:+qi(.5).toFixed(1),gapP95:+qi(.95).toFixed(1)}})()` });
    console.log(a[0], JSON.stringify(r.result.result.value));
  } else if (c === 'profon') {
    await send('Profiler.enable'); await send('Profiler.setSamplingInterval', { interval: 200 }); await send('Profiler.start');
  } else if (c === 'profoff') {
    const r = await send('Profiler.stop'); fs.writeFileSync(a[0], JSON.stringify(r.result.profile));
  } else if (c === 'wait') { await sleep(+a[0]);
  } else if (c === 'cpu') { await send('Emulation.setCPUThrottlingRate', { rate: +a[0] });
  } else if (c === 'eval') {
    const r = await send('Runtime.evaluate', { expression: a.join(' '), awaitPromise: true, returnByValue: true });
    console.log(JSON.stringify(r.result?.result?.value ?? r.result));
  }
}
ws.close();
