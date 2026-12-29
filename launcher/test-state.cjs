/* Click-state regression tests using Node VM and a minimal DOM stub.
 * This exercises UI state logic/rendered strings, not layout or browser API fidelity. */
'use strict';
const {readFileSync} = require("node:fs");
const vm = require("node:vm");
const assert = require("node:assert/strict");
const path=require("node:path");
const nodes=Object.fromEntries(["main","header","dock","toast"].map(id=>[id,{innerHTML:"",textContent:"",scrollTop:0,classList:{add(){},remove(){}},querySelector(){return null}}]));
let click;
const document={getElementById(id){return nodes[id]||null},body:{dataset:{},addEventListener(name,handler){if(name==="click")click=handler}},documentElement:{style:{setProperty(){}},classList:{toggle(){}}}};
const frames=[]; const activeTimers=new Map(); let nextTimer=0;
const window={requestAnimationFrame(cb){frames.push(cb)}};
const stub=vm.createContext({document,window,Date,setInterval(cb,ms){const id=++nextTimer;activeTimers.set(id,ms);return id},clearInterval(id){activeTimers.delete(id)},setTimeout(){return 1},clearTimeout(){},console});
vm.runInContext(readFileSync(path.join(__dirname,"src/main/assets/demo.js"),"utf8"),stub);
const state=(part,pattern)=>assert.match(nodes[part].innerHTML,pattern);
function act(action){click({target:{closest(){return {dataset:{act:action}}}}})}
assert.equal(window.scubyDriveReady,true);
assert.equal(document.body.dataset.enhanced,undefined);
assert.equal([...activeTimers.values()].includes(1000),false);
frames.shift()();frames.shift()();
assert.equal(document.body.dataset.enhanced,'true');
state("dock",/Bản đồ/);state("dock",/Điện thoại/);
state("header",/ScubyDrive/);state("header",/Demo · Đã đỗ/);state("main",/Sơ đồ minh họa/);
act("nav:apps"); state("main",/Apple CarPlay\/Android Auto/);state("main",/YouTube Music/);state("main",/Spotify/);
act("nav:music");state("main",/Entropy/);state("main",/Beach Bunny/);state("main",/Emotional Creature · 2022/);state("main",/3:41/);state("main",/Không phát âm thanh/);
act("media:toggle");state("main",/Đang phát thử/);assert.equal([...activeTimers.values()].includes(1000),true);act("media:toggle");state("main",/Tạm dừng/);assert.equal([...activeTimers.values()].includes(1000),false);act("nav:library");state("main",/Spotify/);state("main",/YouTube Music/);act("source:Spotify");state("main",/Spotify/);act("nav:library");act("source:YouTube Music");state("main",/YouTube Music/);
act("mode");state("header",/Demo · Lái xe/);
for (const s of ['settings','widgets','wallpaper','pair','help','library','pip','boot']) {
  act("nav:"+s);state("main",/Chỉ chỉnh khi đã đỗ/);
}
act("mode");state("header",/Demo · Đã đỗ/);state("main",/Boot Diagnostics/);state("main",/Chưa đo/);state("main",/Không can thiệp/);act("nav:pip");state("main",/Bản xem trước PiP/);
act("nav:bluetooth");state("main",/Chưa có thiết bị/);act("nav:pair");state("main",/Hanh&#39;s Pixel 11 Fold/);
act("pair");state("main",/Hanh&#39;s Pixel 11 Fold/);state("main",/Đã ghép đôi trong bản mô phỏng/);act("disconnect");state("main",/Chưa có thiết bị/);
act("nav:widgets");act("preset:media");act("nav:home");state("main",/Entropy/);act("nav:wallpaper");act("theme:night");assert.equal(document.body.dataset.theme,"night");
act("nav:tires");state("main",/Chỉ hiển thị minh họa/);state("main",/— bar/);
act("nav:phoneConnection");state("main",/Apple CarPlay/);state("main",/Android Auto/);act("sim:CarPlay");assert.match(nodes.toast.textContent,/chưa tích hợp/);
act("nav:settings");act("reset");assert.equal(document.body.dataset.theme,"coast");
assert.equal(typeof window.demoBack,"function");
console.log("PASS: rendered navigation, exact track and demo device labels, play/pause, Spotify/YouTube Music simulated sources, all 8 parked-only screen locks, simulated pairing/unpairing, preset/wallpaper settings, TPMS empty state, projection simulation, reset and demo back callback.");

