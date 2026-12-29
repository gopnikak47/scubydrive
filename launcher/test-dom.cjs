/* Offline DOM/interaction regression. Requires linkedom 0.18.12 as a dev dependency.
 * No browser layout, Android WebView, network behavior, or vehicle behavior is tested. */
'use strict';
const fs=require('fs'), vm=require('vm'), path=require('path'), assert=require('node:assert/strict');
let parseHTML;
try { ({parseHTML}=require('linkedom')); } catch (_) { ({parseHTML}=require('./toolchain/jsdom-test/node_modules/linkedom')); }
const html=fs.readFileSync(path.join(__dirname,'src/main/assets/index.html'),'utf8');
const js=fs.readFileSync(path.join(__dirname,'src/main/assets/demo.js'),'utf8');
const {document,Event}=parseHTML(html);
const window={};
vm.runInContext(js,vm.createContext({document,window,Date,setInterval(){return 1},clearInterval(){},setTimeout(){return 1},clearTimeout(){}}));
const text=id=>document.getElementById(id).textContent;
const has=(id,t)=>assert(text(id).includes(t),id+' missing '+t);
function click(act) {
  const b=[...document.querySelectorAll('button')].find(e=>e.dataset.act===act);
  assert(b,'button absent: '+act);b.dispatchEvent(new Event('click',{bubbles:true}));
}
assert.equal(window.scubyDriveReady,true);has('dock','Bản đồ');has('dock','Điện thoại');has('header','ScubyDrive');has('header','Demo · Đã đỗ');has('main','Sơ đồ minh họa');
click('nav:music'); // unavailable on home except the chevron, also nav:music
has('main','Beach Bunny'); has('main','3:41');has('main','Không phát âm thanh');click('nav:library');has('main','Spotify');has('main','YouTube Music');click('source:Spotify');has('main','Spotify');click('nav:library');click('source:YouTube Music');has('main','YouTube Music');
click('mode');has('header','Demo · Lái xe');
click('nav:settings');has('main','Chỉ chỉnh khi đã đỗ');click('mode');has('main','Giao diện và thao tác');
click('nav:settings');click('nav:boot');has('main','Boot Diagnostics');has('main','Chưa đo');click('nav:apps');has('main','YouTube Music');has('main','Apple CarPlay/Android Auto');click('nav:bluetooth');click('nav:pair');
has('main',"Hanh's Pixel 11 Fold");click('pair');has('main','Đã ghép đôi trong bản mô phỏng');click('disconnect');has('main','Chưa có thiết bị');
click('nav:apps');click('nav:tires');has('main','— bar');has('main','Không đọc dữ liệu cảm biến');
console.log('PASS (LinkeDOM): parsed HTML and real synthetic DOM click event path for home, music, simulated Spotify / YouTube Music, mode gating, settings, app drawer, Bluetooth pairing/unpairing and TPMS mock. No browser layout or Android device test.');

