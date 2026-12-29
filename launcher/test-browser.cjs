/* Desktop Chromium smoke test (optional Playwright + Chromium, not Android WebView). */
'use strict';
const assert = require('node:assert/strict');
const {pathToFileURL} = require('node:url');
const path = require('node:path');
const {chromium} = require('playwright');

(async()=>{
  const browser = await chromium.launch({
    headless:true,
    ...(process.env.CHROMIUM_PATH ? {executablePath:process.env.CHROMIUM_PATH} : {}),
  });
  try {
    for (const [width,height] of [[2000,1200],[1280,720],[800,480]]) {
      const page = await browser.newPage({viewport:{width,height}});
      const errors = [], external = [];
      page.on('pageerror', e=>errors.push(e.message));
      page.on('request', r=>{if(!r.url().startsWith('file:')&&!r.url().startsWith('data:'))external.push(r.url())});
      await page.goto(pathToFileURL(path.join(__dirname,'src/main/assets/index.html')).href);
      await page.waitForFunction(()=>window.scubyDriveReady === true && document.body.dataset.enhanced === 'true');
      const nav=action=>page.locator('button[data-act="'+action+'"]').first().click();
      const text=async(id,expected)=>assert.match(await page.locator(id).innerText(),expected);
      await text('#main',/Sơ đồ minh họa/);
      assert.equal(await page.locator('#dock button').count(),6);
      assert.equal(await page.locator('#dock').evaluate(el=>el.scrollWidth <= el.clientWidth+1),true);
      await nav('nav:apps');
      await text('#main',/YouTube Music/);
      assert.equal(await page.locator('#main .grid button').count(),10);
      await nav('source:YouTube Music');await text('#main',/YouTube Music/);
      await nav('nav:settings');await nav('nav:boot');await text('#main',/Chưa đo/);
      await nav('mode');await nav('nav:settings');await text('#main',/Chỉ chỉnh khi đã đỗ/);
      await nav('mode');await nav('nav:home');
      if(process.env.PREVIEW_DIR){
        await page.screenshot({path:path.join(process.env.PREVIEW_DIR,'home-'+width+'.png')});
        await nav('nav:apps');await page.screenshot({path:path.join(process.env.PREVIEW_DIR,'apps-'+width+'.png')});
      }
      assert.deepEqual(errors,[]);
      assert.deepEqual(external,[]);
      await page.close();
      console.log('PASS Chromium '+width+'x'+height+' UI, app drawer, parked gate, ready flag, no external requests.');
    }
  } finally {await browser.close()}
})().catch(e=>{console.error(e);process.exitCode=1});
