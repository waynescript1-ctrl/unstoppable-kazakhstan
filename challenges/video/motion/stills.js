// Saves single frames of a timeline: node stills.js page.html outdir t1 t2 ...
const path = require('path');
const { chromium } = require(path.resolve(__dirname, '../../zingo-mobile/node_modules/playwright'));
(async () => {
  const [page, dir, ...ts] = process.argv.slice(2);
  const browser = await chromium.launch({ executablePath: '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome', args: ['--allow-file-access-from-files'] });
  const tab = await browser.newPage({ viewport: { width: 1920, height: 1080 } });
  const errors = [];
  tab.on('pageerror', e => errors.push(String(e)));
  await tab.goto('file://' + path.resolve(page));
  await tab.evaluate(() => document.fonts.ready);
  await tab.waitForTimeout(800);
  for (const t of ts) { await tab.evaluate(x => window.render(x), Number(t)); await tab.screenshot({ path: `${dir}/${t}.jpg`, quality: 80, type: 'jpeg' }); }
  await browser.close();
  console.log(errors.length ? errors.join('\n') : 'no errors');
})();
