// Renders an HTML timeline (window.render(t), window.DURATION) to MP4.
// usage: node render.js page.html out.mp4 [fps] [subframes] [from] [to]
const fs = require('fs');
const path = require('path');
const { spawn } = require('child_process');
const { chromium } = require(path.resolve(__dirname, '../../zingo-mobile/node_modules/playwright'));

function build(page) {
  if (!page.endsWith('.template.html')) return path.resolve(page);
  const shots = path.resolve(__dirname, '../../unstoppable-kazakhstan/docs/kazakhstan-edition');
  let svg = fs.readFileSync(path.resolve(__dirname, '../../pipeline.svg'), 'utf8');
  svg = svg.replace(/<rect width="1200" height="560" fill="#0b0f15"\/>/, '')
    .replace(/<text x="40" y="52"[^]*?<\/text>\s*<text x="40" y="78"[^]*?<\/text>/, '')
    .replace(/<text x="40" y="528"[^]*?<\/text>/, '')
    .replace('viewBox="0 0 1200 560"', 'viewBox="20 100 1180 400"');
  const html = fs.readFileSync(page, 'utf8').replaceAll('{{SHOTS}}', 'file://' + shots).replace('{{PIPELINE}}', svg)
    .replaceAll('{{JOURNAL}}', 'file://' + path.resolve(__dirname, '../journal'))
    .replaceAll('{{NOTES}}', 'file://' + path.resolve(__dirname, '../../zingo-mobile/docs/zcashme-check'));
  const out = path.resolve(page.replace('.template.html', '.html'));
  fs.writeFileSync(out, html);
  return out;
}

(async () => {
  const [page, out, fpsArg, subArg, fromArg, toArg] = process.argv.slice(2);
  const fps = Number(fpsArg || 30), sub = Number(subArg || 1);
  const browser = await chromium.launch({
    executablePath: '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome',
    args: ['--allow-file-access-from-files'],
  });
  const tab = await browser.newPage({ viewport: { width: 1920, height: 1080 } });
  await tab.goto('file://' + build(page));
  await tab.evaluate(() => document.fonts.ready);
  await tab.waitForTimeout(800);
  const duration = await tab.evaluate(() => window.DURATION);
  const from = Number(fromArg || 0), to = Number(toArg || duration);
  const vf = sub > 1 ? ['-vf', `tmix=frames=${sub},select='not(mod(n\\,${sub}))',setpts=N/${fps}/TB`] : [];
  const ff = spawn('ffmpeg', ['-loglevel', 'error', '-y', '-f', 'image2pipe', '-framerate', String(fps * sub),
    '-i', '-', ...vf, '-r', String(fps), '-c:v', 'libx264', '-crf', '16', '-preset', 'slow', '-pix_fmt', 'yuv420p', out],
    { stdio: ['pipe', 'inherit', 'inherit'] });
  const frames = Math.round((to - from) * fps * sub);
  for (let i = 0; i < frames; i++) {
    await tab.evaluate(t => window.render(t), from + i / (fps * sub));
    const shot = await tab.screenshot({ type: 'jpeg', quality: 94 });
    if (!ff.stdin.write(shot)) await new Promise(r => ff.stdin.once('drain', r));
  }
  ff.stdin.end();
  await new Promise(r => ff.on('close', r));
  await browser.close();
  console.log('frames', frames, 'seconds', to - from);
})();
