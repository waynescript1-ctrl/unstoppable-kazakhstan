// node v2_stills.js page.html outdir [frac] : one still per shot (at frac of the shot after its chapter card) + writes ../v2/timing.<video>.json
const fs = require('fs'), path = require('path');
const { chromium } = require(path.resolve(__dirname, '../../zingo-mobile/node_modules/playwright'));
(async () => {
  const [page, dir, fr, only] = process.argv.slice(2); const frac = Number(fr || .8);
  const browser = await chromium.launch({ executablePath: '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome', args: ['--allow-file-access-from-files'] });
  const tab = await browser.newPage({ viewport: { width: 1920, height: 1080 } });
  const errors = []; tab.on('pageerror', e => errors.push(String(e))); tab.on('console', m => { if (m.type() === 'error') errors.push(m.text()); });
  await tab.goto('file://' + path.resolve(page)); await tab.evaluate(() => document.fonts.ready); await tab.waitForTimeout(500);
  const T = await tab.evaluate(() => window.TIMING), D = await tab.evaluate(() => window.DURATION);
  const name = await tab.evaluate(() => document.body.dataset.video);
  fs.mkdirSync(dir, { recursive: true });
  fs.writeFileSync(path.resolve(__dirname, `../v2/timing.${name}.json`), JSON.stringify({ video: name, duration: +D.toFixed(2), fps: 30, words_per_second: 2.3, note: 'start = shot start; voice_at = when its narration line should begin', shots: T }, null, 1));
  for (const s of T) {
    if (only && !only.split(',').includes(String(s.shot))) continue;
    const t = s.start + (s.voice_at - s.start) + (s.dur - (s.voice_at - s.start)) * frac;
    await tab.evaluate(x => window.render(x), t);
    await tab.screenshot({ path: `${dir}/${name}_${String(s.shot).padStart(2, '0')}.jpg`, quality: 80, type: 'jpeg' });
  }
  await browser.close();
  console.log('duration', D.toFixed(2), 'shots', T.length, errors.length ? 'ERRORS\n' + errors.join('\n') : 'no errors');
})();
