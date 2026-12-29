/* Android standalone bench experience. Desktop demo.js remains separate.
 * No JS interface, arbitrary URL, permissions, app enumeration, or data collection. */
(function(){
"use strict";
if (!window.location || (window.location.search !== '?native=1' && !String(window.location.pathname || '').endsWith('/bench.html'))) return;
window.scubyBench = true;
const $=id=>document.getElementById(id);
const header=$('header'),main=$('main'),dock=$('dock');
const S={screen:'home',history:[],enabled:false,maps:false,spotify:false,youtube:false,diplay:false,theme:'coast',preset:'navigation',large:false};
const icons={
 home:'M3 11 12 3l9 8v10H5V11m4 10v-7h6v7',
 map:'M3 6l6-3 6 3 6-3v15l-6 3-6-3-6 3z M9 3v15m6-12v15',
 music:'M10 18V5l10-2v13M10 18a3 3 0 1 1-6 0 3 3 0 0 1 6 0M20 16a3 3 0 1 1-6 0 3 3 0 0 1 6 0',
 phone:'M4 3h5l2 5-3 3q2 4 5 5l3-3 5 2v5C10 22 2 12 4 3z',
 apps:'M4 4h6v6H4z M14 4h6v6h-6z M4 14h6v6H4z M14 14h6v6h-6z',
 settings:'M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8M12 2v3m0 14v3M2 12h3m14 0h3M5 5l2 2m10 10 2 2M5 19l2-2M17 7l2-2',
 bluetooth:'M6 7l12 10-6 5V2l6 5L6 17',connect:'M4 4h16v12H4zM9 20h6M12 16v4M5 10h14',
 tire:'M9 4h6l3 4v12H6V8zm0 0v16m6-16v16M6 10h12M6 16h12',
 check:'m5 12 4 4L19 6',wall:'M3 4h18v16H3zM4 18l6-7 4 4 3-3 4 3M16 7h.01',
 arrow:'m9 5 7 7-7 7',back:'m15 4-8 8 8 8',info:'M12 3a9 9 0 1 0 0 18A9 9 0 0 0 12 3M12 10v7m0-10h.01'};
const navs=[['home','Trang chủ','home'],['map','Bản đồ','map'],['media','Nhạc','music'],['phone','Điện thoại','phone'],['apps','Ứng dụng','apps'],['settings','Cài đặt','settings']];
const labels={home:'Trang chủ',map:'Bản đồ',media:'Nhạc',phone:'Điện thoại',apps:'Ứng dụng',settings:'Cài đặt',bluetooth:'Bluetooth',projection:'Kết nối điện thoại',tpms:'Áp suất lốp',boot:'Khởi động'};
const path=i=>'<svg class="icon" viewBox="0 0 24 24" aria-hidden="true"><path d="'+(icons[i]||icons.info)+'"/></svg>';
const tag=(s,cls='')=>'<span class="tag '+cls+'">'+s+'</span>';
function nav(label,dest,icon='arrow',cls=''){return '<button type="button" class="'+cls+'" data-nav="'+dest+'">'+path(icon)+label+'</button>'}
function link(label,cmd,icon,cls='',enabled=true){
 return enabled?'<a class="native-link '+cls+'" href="scubydrive://bench/'+cmd+'">'+path(icon)+label+'</a>':
 '<button type="button" class="'+cls+'" disabled>'+path(icon)+label+'</button>';
}
function infoTile(title,desc,dest,ic){return '<button type="button" class="glass tile" data-nav="'+dest+'">'+path(ic)+'<div><h2>'+title+'</h2><p class="fine">'+desc+'</p></div></button>'}
function installed(yes){return !S.enabled?'Chưa kiểm tra':yes?'Có ứng dụng mở được':'Chưa cài hoặc không mở được'}
function actionTile(title,desc,cmd,ic,enabled){return '<article class="glass pad bench-card"><div>'+path(ic)+'<h2>'+title+'</h2><p class="fine">'+desc+'</p></div>'+link('Mở ứng dụng',cmd,'arrow','primary',enabled)+'</article>'}
function panel(title,sub,contents){return '<div class="screen small-screen"><section class="glass banner"><div><h2 class="title">'+title+'</h2><p class="fine">'+sub+'</p></div>'+nav('Trang chủ','home','home')+'</section>'+contents+'</div>'}
function gate(){
 if(S.enabled)return '<div class="bench-indicator">'+tag('Bản thử độc lập','')+link('Tắt tích hợp thử','disable','info','subtle')+'</div>';
 return '<div class="bench-indicator">'+tag('Chưa xác nhận thiết bị độc lập','warn')+link('Bắt đầu thử nghiệm','enable','check','primary')+'</div>';
}
function updateClock(){
 const clock=$('clock'); if(!clock)return;
 const d=new Date();
 clock.textContent=String(d.getHours()).padStart(2,'0')+':'+String(d.getMinutes()).padStart(2,'0');
}
function home(){
 const mapCard='<section class="map-panel bench-map"><div class="map-top">'+tag('Google Maps · Không phải bản đồ trực tiếp')+'</div><div class="map-bottom"><div><h2>Bản đồ</h2><p class="fine">'+installed(S.maps)+'</p></div>'+link('Mở Google Maps','maps','map','primary',S.enabled&&S.maps)+'</div></section>';
 const mediaCard='<section class="glass pad bench-card"><div><h2>Nghe nhạc</h2><p class="fine">Mở trình phát đã cài. Không mô phỏng bài đang phát.</p></div><div class="mini-controls">'+link('YouTube Music','youtube-music','music','primary',S.enabled&&S.youtube)+link('Spotify','spotify','music','subtle',S.enabled&&S.spotify)+'</div></section>';
 const phoneCard='<section class="glass pad bench-card"><div><h2>Điện thoại</h2><p class="fine">Rảnh tay OEM chưa xác minh</p></div>'+link('Mở bàn phím gọi','dialer','phone','subtle',S.enabled)+'</section>';
 const status='<div class="statusbar">'+infoTile('Bluetooth','Chưa xác minh','bluetooth','bluetooth')+infoTile('Kết nối điện thoại',S.enabled?(S.diplay?'DiPlay có mặt · chưa xác minh':'Chưa có DiPlay'):'Chưa kiểm tra','projection','connect')+infoTile('Áp suất lốp','TT —  TP —  ST —  SP —','tpms','tire')+'</div>';
 if(S.preset==='minimal')return '<div class="screen home">'+ '<div class="screen compact">'+infoTile('Bản đồ',installed(S.maps),'map','map')+infoTile('Nhạc','YouTube Music / Spotify','media','music')+infoTile('Điện thoại','Mở giao diện gọi','phone','phone')+'</div>'+status+'</div>';
 if(S.preset==='media')return '<div class="screen home"><div class="home-grid">'+mediaCard+'<div class="stack">'+mapCard+phoneCard+'</div></div>'+status+'</div>';
 return '<div class="screen home"><div class="home-grid">'+mapCard+'<div class="stack">'+mediaCard+phoneCard+'</div></div>'+status+'</div>';
}
function apps(){return panel('Ứng dụng','Lối tắt tiêu chuẩn Android, không quét toàn bộ ứng dụng.', '<div class="screen bench-grid">'+
 actionTile('Google Maps',installed(S.maps),'maps','map',S.enabled&&S.maps)+actionTile('YouTube Music',installed(S.youtube),'youtube-music','music',S.enabled&&S.youtube)+actionTile('Spotify',installed(S.spotify),'spotify','music',S.enabled&&S.spotify)+
 infoTile('Điện thoại','Giao diện gọi mặc định','phone','phone')+infoTile('Bluetooth','Cài đặt chuẩn Android','bluetooth','bluetooth')+infoTile('DiPlay / CarPlay','Chưa xác minh tương thích','projection','connect')+
 infoTile('Áp suất lốp','Chưa có dữ liệu','tpms','tire')+infoTile('Cài đặt','Giao diện và bố cục','settings','settings')+'</div>')}
function media(){return panel('Nghe nhạc','Mở ứng dụng chính thức đã cài. Không điều khiển nền, không nhúng video.', '<div class="screen cards3">'+actionTile('YouTube Music',installed(S.youtube),'youtube-music','music',S.enabled&&S.youtube)+actionTile('Spotify',installed(S.spotify),'spotify','music',S.enabled&&S.spotify)+infoTile('Bluetooth','Mở cài đặt hệ thống; chưa xác minh âm thanh rảnh tay','bluetooth','bluetooth')+'</div>')}
function map(){return panel('Bản đồ','Google Maps mở trong ứng dụng riêng; không có bản đồ trực tiếp bên trong launcher.', '<div class="screen two"><section class="glass pad centerpanel">'+path('map')+'<h2>Google Maps</h2>'+tag(installed(S.maps))+'</section><section class="glass pad detail"><h2 class="title">Điều hướng</h2><p class="subtitle">Không đọc vị trí, không điều khiển hành trình qua ScubyDrive.</p>'+link('Mở Google Maps','maps','map','primary',S.enabled&&S.maps)+'</section></div>')}
function phone(){return panel('Điện thoại','Giao diện Android tiêu chuẩn, không đọc danh bạ hoặc tự gọi.', '<div class="screen cards3">'+actionTile('Bàn phím gọi','Mở ứng dụng gọi mặc định','dialer','phone',S.enabled)+infoTile('Bluetooth','Quản lý kết nối bằng Android','bluetooth','bluetooth')+infoTile('Kết nối điện thoại','Điều kiện tích hợp','projection','connect')+'</div>')}
function bluetooth(){return panel('Bluetooth','Chỉ mở giao diện cài đặt chuẩn trên thiết bị độc lập.', '<div class="screen two"><section class="glass pad centerpanel">'+path('bluetooth')+'<h2>Bluetooth</h2>'+tag('Trạng thái chưa xác minh')+'</section><section class="glass pad pane"><h2 class="title">Kết nối điện thoại</h2><p class="subtitle">Không tự ghép đôi, kết nối lại, đọc tên điện thoại hay giữ ứng dụng OEM chạy nền. HFP và cuộc gọi vẫn do Android/OEM quản lý.</p><div class="rows" style="margin-top:1em">'+link('Mở cài đặt Bluetooth','bluetooth','bluetooth','primary',S.enabled)+'</div></section></div>')}
function projection(){return panel('Kết nối điện thoại','Không tự mở hoặc cài DiPlay trên thiết bị chưa xác minh.', '<div class="screen cards3"><section class="glass pad bench-card"><div>'+path('connect')+'<h2>DiPlay / CarPlay</h2><p class="fine">'+(!S.enabled?'Chưa kiểm tra':S.diplay?'Có package DiPlay; chưa xác minh nguồn và khả năng hoạt động':'Không thấy package DiPlay')+'</p></div>'+tag('Cần đánh giá tương thích','warn')+'</section><section class="glass pad bench-card"><div>'+path('connect')+'<h2>Android Auto</h2><p class="fine">Chưa tích hợp đầu nhận hoặc projection.</p></div>'+tag('Chưa hỗ trợ')+'</section>'+infoTile('Bluetooth','Mở giao diện chuẩn Android','bluetooth','bluetooth')+'</div>')}
function tpms(){return panel('Áp suất lốp','Chưa có API TPMS được hãng xác minh. Không hiển thị số liệu giả.', '<section class="glass pad tire-grid"><div class="tire-column"><div class="row">Trước trái<h2>— bar</h2></div><div class="row">Sau trái<h2>— bar</h2></div></div><div class="carshape">'+path('tire')+'</div><div class="tire-column"><div class="row">Trước phải<h2>— bar</h2></div><div class="row">Sau phải<h2>— bar</h2></div></div></section>')}
function settings(){return '<div class="screen two"><section class="glass pad pane"><h2 class="title">Cài đặt</h2><p class="fine">Thiết lập được lưu riêng trong ScubyDrive.</p><div class="rows" style="margin-top:1em">'+nav('Khởi động','boot','info')+nav('Kết nối','projection','connect')+nav('Bluetooth','bluetooth','bluetooth')+link('Khôi phục mặc định','reset','settings')+'</div></section><section class="glass pad pane"><h2 class="title">Cá nhân hóa</h2><div class="row"><div><strong>Hình nền</strong><p class="fine">Chỉ thay nền ứng dụng</p></div><div class="bench-options">'+link('Bờ biển','theme-coast','wall',S.theme==='coast'?'primary':'')+link('Đêm','theme-night','wall',S.theme==='night'?'primary':'')+'</div></div><div class="row"><strong>Cỡ chữ</strong><div class="bench-options">'+link('Chuẩn','font-normal','check',!S.large?'primary':'')+link('Lớn','font-large','check',S.large?'primary':'')+'</div></div><div class="row"><strong>Bố cục</strong><div class="bench-options">'+link('Bản đồ','preset-navigation','map',S.preset==='navigation'?'primary':'')+link('Nhạc','preset-media','music',S.preset==='media'?'primary':'')+link('Tối giản','preset-minimal','home',S.preset==='minimal'?'primary':'')+'</div></div><div class="row"><div><strong>ScubyDrive V7 Bench</strong><p class="fine">Android 10 • ứng dụng độc lập, không thay Home OEM.</p></div></div></section></div>'}
function boot(){return panel('Boot Diagnostics','Honda City 2018 · Zestech ZX10+ (chưa xác minh trên xe).','<section class="glass pad pane"><div class="row"><strong>Cold Boot Android</strong>'+tag('Chưa đo')+'</div><div class="row"><strong>Sleep / Resume</strong>'+tag('Chưa xác minh')+'</div><div class="row"><strong>Launcher startup</strong>'+tag('Chưa đo trên AHU')+'</div><div class="row"><strong>Camera 360 OEM</strong>'+tag('Không can thiệp')+'</div></section>')}
const pages={home,apps,media,map,phone,bluetooth,projection,tpms,settings,boot};
function render(){
 document.body.dataset.theme=S.theme;
 document.documentElement.classList.toggle('large',S.large);
 header.innerHTML='<div class="brand"><span id="clock"></span><div><strong>ScubyDrive</strong><small>'+labels[S.screen]+' · V7 Bench</small></div></div>'+gate();
 updateClock();
 dock.innerHTML=navs.map(([id,label,ic])=>nav(label,id,ic,S.screen===id?'active':'')).join('');
 main.innerHTML=pages[S.screen](); main.scrollTop=0;
}
function navigate(screen){if(!pages[screen]||screen===S.screen)return;S.history.push(S.screen);S.screen=screen;render()}
document.body.addEventListener('click',e=>{const el=e.target.closest('button[data-nav]');if(el)navigate(el.dataset.nav)});
window.scubyBackHandled=()=>{if(S.history.length){S.screen=S.history.pop();render();return true}if(S.screen!=='home'){S.screen='home';render();return true}return false};
window.scubyNativeState=(enabled,maps,spotify,youtube,diplay,theme,preset,large)=>{
 S.enabled=enabled===true; S.maps=S.enabled&&maps===true; S.spotify=S.enabled&&spotify===true; S.youtube=S.enabled&&youtube===true; S.diplay=S.enabled&&diplay===true;
 S.theme=theme==='night'?'night':'coast'; S.preset=['navigation','media','minimal'].includes(preset)?preset:'navigation';S.large=large===true;render();
};
render();window.scubyDriveReady=true;
// Decorative work follows the primary render, not a forced splash duration.
const enhance=()=>document.body.dataset.enhanced='true';
if(typeof window.requestAnimationFrame==='function')window.requestAnimationFrame(()=>window.requestAnimationFrame(enhance));else enhance();
setInterval(()=>{if(!document.hidden)updateClock()},60000);
})();
