'use strict';
const stage = document.querySelector('#stage');
const header = document.querySelector('#header');
const view = document.querySelector('#view');
const overlay = document.querySelector('#overlay');
const toast = document.querySelector('#toast');
const reducedMotion = matchMedia('(prefers-reduced-motion: reduce)');
const icon = name => '<i data-lucide="' + name + '" aria-hidden="true"></i>';
const escapeText = value => value.replace(/[&<>"']/g, char => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[char]));
const button = (action, text, cls = '', attributes = '') => '<button data-action="' + action + '" class="' + cls + '" ' + attributes + '>' + text + '</button>';
const art = name => 'assets/' + name + '.jpg';
const brand = '<svg viewBox="110 145 315 260" aria-hidden="true"><path d="M234 187c0-13 15-21 26-14l91 53c11 7 11 23 0 30l-91 53c-11 7-26-1-26-14Z" fill="currentColor"/><path d="M151 202c0 100 55 170 140 170 53 0 95-28 114-48" fill="none" stroke="currentColor" stroke-width="12" stroke-linecap="round"/></svg><span>Joyfin</span>';
const shows = [
  {name:'人生切割术',english:'Severance',year:'2022',score:8.7,seasons:2,image:'episode-0-14',line:'工作与生活之间，藏着另一个你。',plot:'马克接受了“切割”手术，将工作与生活的记忆彻底分离。当一位神秘同事出现在工作之外，他开始怀疑这份看似完美的平衡。',quality:'Dolby Vision',progress:42,episode:3},
  {name:'羊毛战记',english:'Silo',year:'2023',score:8.2,seasons:2,image:'episode-1-0',line:'地下之外，世界究竟是什么模样？',plot:'在一个危机四伏的未来，人类生活在地下深处的巨大筒仓里。工程师朱丽叶循着线索，追查这座封闭世界不允许被问起的秘密。',quality:'HDR10',progress:63,episode:5},
  {name:'最后生还者',english:'The Last of Us',year:'2023',score:9.0,seasons:1,image:'episode-2-0',line:'在世界尽头，找到彼此。',plot:'文明崩塌二十年后，乔尔接下护送少女艾莉穿越隔离区的任务。一段横跨荒野与废墟的旅程，让两个孤独的灵魂建立起难以割舍的羁绊。',quality:'Dolby Vision',progress:26,episode:2},
  {name:'熊家餐馆',english:'The Bear',year:'2022',score:8.6,seasons:3,image:'episode-3-0',line:'每一道菜，都是一次重新开始。',plot:'年轻厨师卡米回到芝加哥，接手家族留下的三明治店。他与个性鲜明的厨房伙伴，在忙乱的日常中寻找重新开始的可能。',quality:'HDR10',progress:76,episode:6},
  {name:'流人',english:'Slow Horses',year:'2022',score:8.5,seasons:4,image:'episode-4-0',line:'被遗忘的特工，从不按常理出牌。',plot:'一群被情报机构边缘化的特工，在杰克逊·兰姆的带领下处理无人问津的任务。一场意外危机，让这支不被期待的团队重新走到风暴中心。',quality:'Dolby Vision',progress:0,episode:1},
  {name:'暗黑',english:'Dark',year:'2017',score:8.9,seasons:3,image:'episode-5-0',line:'终点，也是起点。',plot:'一名孩子的失踪打破了温登小镇的平静。四个家庭的秘密与命运交错，过去、现在与未来之间的界线逐渐变得模糊。',quality:'HDR10',progress:0,episode:1},
  {name:'为全人类',english:'For All Mankind',year:'2019',score:8.6,seasons:4,image:'episode-6-0',line:'如果太空竞赛从未结束。',plot:'宇航员、工程师与他们的家人，在另一条历史轨迹上不断挑战边界，也承担探索带来的代价。',quality:'Dolby Vision',progress:0,episode:1}
];
const episodeNames = [['地狱好消息','半循环','永远','真实的你','视线与设计','捉迷藏','挑衅爵士','晚餐是什么？','我们是谁'],['你好，柯贝尔女士','再见，塞尔维格太太','谁还活着？','沃伊的峡谷','特洛伊的木马','阿提拉','赤赫布里的秘密','甜蜜维特里奥尔','合规','冷港']];
const lengths = [[57,53,56,46,43,40,49,46,40],[57,47,53,51,49,50,50,37,44,76]];
const state = {page:'home',category:'欧美剧',show:0,hero:0,season:1,episode:3,filter:'全部',sort:'最近添加',panel:'',audio:0,subtitle:1,speed:1,diagnostics:false,paused:false,controls:true,progress:42,source:'OpenSubtitles',subtitleResults:false,query:'',saved:new Set(),homeScroll:0,returnPage:'home',searching:false};
let toastTimer;
let heroTimer;
let panelTrigger;
let searchResume = false;
const destinations = [];
const panelParents = [];

function fit() {
  const scale = Math.min(innerWidth / 1920, innerHeight / 1080);
  stage.style.transform = 'scale(' + scale + ')';
  stage.style.left = (innerWidth - 1920 * scale) / 2 + 'px';
  stage.style.top = (innerHeight - 1080 * scale) / 2 + 'px';
}
function icons() { lucide.createIcons({attrs:{'stroke-width':1.7}}); }
function notify(text) {
  clearTimeout(toastTimer);
  toast.textContent = text;
  toast.hidden = false;
  toastTimer = setTimeout(() => toast.hidden = true, 2200);
}
function metadata(show, detail = false) {
  return '<div class="metadata"><span class="rating">' + icon('star') + show.score.toFixed(1) + '</span><span>' + show.year + '</span><span>' + show.seasons + ' 季</span><span class="badge quality">4K</span><span class="badge">HDR10</span><span class="badge dv">◧ Dolby Vision</span>' + (detail ? '<span class="badge">DTS-HD</span>' : '') + '</div>';
}
function heroCopy(id, detail = false) {
  const show = shows[id];
  return (detail ? '' : '<p class="eyebrow">今晚精选</p>') + '<h1 class="show-logo" aria-label="' + show.name + '">' + (detail ? show.english : show.name) + '</h1>' + (detail ? '' : '<span class="original">' + show.english + '</span>') + metadata(show, detail) + '<p class="hero-desc">' + (detail ? show.plot : show.line) + '</p><div class="actions">' + button('play',icon('play') + (detail ? '继续播放 · 第 ' + state.episode + ' 集' : '播放'),'action primary') + (detail ? button('save',icon(state.saved.has(id) ? 'check' : 'plus'), 'action square', 'aria-label="' + (state.saved.has(id) ? '取消收藏' : '收藏') + '" aria-pressed="' + state.saved.has(id) + '"') : button('detail:' + id,icon('info') + '详情','action')) + '</div>';
}
function card(id, watching = false) {
  const show = shows[id];
  return button('detail:' + id, '<img src="' + art(show.image) + '" alt="" loading="lazy"><span class="corner' + (watching ? '' : ' right') + '">' + (watching ? 'S1 E' + show.episode : '4K') + '</span><span class="card-hover-play">' + icon('play') + '</span><div class="card-copy"><h3>' + show.name + '</h3></div>' + (watching ? '<div class="card-progress"><span style="width:' + show.progress + '%"></span></div>' : ''),'media-card', 'data-show="' + id + '" aria-label="' + show.name + (watching ? '，继续观看第' + show.episode + '集' : '，查看详情') + '"');
}
function shelf(title, ids, watching = false) {
  return '<section class="shelf"><div class="section-head"><h2>' + title + '</h2></div><div class="rail">' + ids.map(id => card(id,watching)).join('') + '</div></section>';
}
function renderHeader() {
  header.hidden = state.page === 'player';
  header.classList.toggle('searching',state.page === 'search');
  header.innerHTML = button('home',brand,'brand','aria-label="Joyfin 首页"') + '<nav class="nav" aria-label="主导航">' + ['首页','日番','国漫','欧美剧'].map(name => button(name === '首页' ? 'home' : 'library:' + name,name,'',(state.page === 'home' && name === '首页' || state.page === 'library' && name === state.category) ? 'aria-current="page"' : '')).join('') + '</nav>' + '<div class="header-tools">' + button('search',icon('search'),'icon-btn','aria-label="搜索"') + button('panel:settings',icon('settings-2'),'icon-btn','aria-label="设置"') + '<span class="clock">' + new Date().toTimeString().slice(0,5) + '</span>' + button('panel:settings','J','icon-btn avatar','aria-label="账号"') + '</div>';
  if (state.page === 'search') header.querySelector('.nav').insertAdjacentHTML('afterend','<form class="search-form" id="media-search"><input id="media-query" type="search" autocomplete="off" placeholder="搜索电影、剧集" aria-label="搜索电影、剧集" value="' + escapeText(state.query) + '">' + button('submit-search',icon('search'),'action primary','type="submit" aria-label="搜索作品"') + '</form>');
}
function homeView() {
  return '<section class="hero"><div class="hero-art">' + shows.map((show,id) => '<img class="hero-image' + (id === state.hero ? ' on' : '') + '" data-hero="' + id + '" src="' + art(show.image) + '" alt=""' + (id === 0 ? ' fetchpriority="high"' : '') + '>').join('') + '</div><div class="hero-copy" id="hero-copy">' + heroCopy(state.hero) + '</div><div class="hero-position">' + shows.slice(0,4).map((_,i) => '<span class="' + (i === state.hero % 4 ? 'on' : '') + '"></span>').join('') + '<b>01 / 04</b></div></section><div class="shelves">' + shelf('继续观看',[0,1,2,3],true) + shelf('最近添加',[4,2,6,5,1,3,0]) + shelf('高分推荐',[5,2,0,6,3,4,1]) + '</div>';
}
function libraryItems() {
  const list = shows.map((_,i) => i).filter(id => (state.category === '欧美剧' || state.category === '媒体库') && (state.filter !== '未看' || shows[id].progress === 0) && (state.filter !== '高分' || shows[id].score >= 8.7));
  return state.sort === '评分优先' ? list.sort((a,b) => shows[b].score - shows[a].score) : list.reverse();
}
function libraryView() {
  const ids = libraryItems();
  return '<section class="library"><div class="page-heading"><h1>' + state.category + '</h1><span class="count">' + ids.length + ' 部作品</span></div><div class="filters">' + ['全部','未看','高分','4K HDR'].map(name => button('filter:' + name,(name === '高分' ? icon('star') : '') + name,'chip' + (state.filter === name ? ' active' : ''),'aria-pressed="' + (state.filter === name) + '"')).join('') + button('sort',icon('arrow-down-wide-narrow') + state.sort + icon('chevron-down'),'chip sort') + '</div><div class="grid">' + (ids.length ? ids.map(id => card(id)).join('') : '<div class="empty">' + icon('film') + '暂无' + state.category + '作品</div>') + '</div></section>';
}
function episodesView() {
  const names = state.show === 0 ? episodeNames[state.season - 1] : [shows[state.show].line,'新的线索','风暴将至','另一条路','未解之谜','回到起点'];
  return names.map((name,i) => button('episode:' + (i+1),'<img src="' + art(state.show === 0 ? 'episode-0-' + (i + (state.season === 2 ? 9 : 0)) : shows[state.show].image) + '" alt="" loading="lazy">' + (i < 2 ? '<span class="corner right">' + icon('check') + '</span>' : '') + '<span class="card-hover-play">' + icon('play') + '</span><div class="card-copy"><h3>' + name + '</h3><div class="episode-caption"><span>第 ' + (i+1) + ' 集</span><span>' + lengths[state.season === 2 ? 1 : 0][i] + ' 分钟</span></div></div>' + (i === state.episode - 1 ? '<div class="card-progress"><span style="width:42%"></span></div>' : ''),'media-card episode-card','aria-label="播放第' + (i+1) + '集 ' + name + '"')).join('');
}
function detailView() {
  const show = shows[state.show];
  return '<section class="hero detail-hero"><div class="hero-art"><img class="hero-image on" src="' + art(show.image) + '" alt=""></div><div class="hero-copy">' + heroCopy(state.show,true) + '</div><section class="shelf episode-shelf"><div class="section-head"><h2 id="episodes-heading">第 ' + state.season + ' 季 · 剧集</h2>' + button('panel:seasons','<img src="' + art(state.show === 0 ? 'season-0-' + state.season : 'poster-' + state.show) + '" alt=""><span>第 ' + state.season + ' 季</span>' + icon('chevron-down'),'season-entry','aria-label="选择季度" aria-haspopup="dialog"') + '</div><div class="rail" id="episodes" aria-labelledby="episodes-heading">' + episodesView() + '</div></section></section><section class="below-detail"><h2>演职人员</h2><div class="cast">' + ['Adam Scott','Tramell Tillman','Britt Lower','Zach Cherry'].map((name,i) => '<div class="person"><img src="' + art('person-' + i) + '" alt=""><div><strong>' + name + '</strong>' + ['马克','米尔奇克','赫莉','迪伦'][i] + '</div></div>').join('') + '</div></section>';
}
function currentEpisodeName() {
  return state.show === 0 ? episodeNames[state.season - 1][state.episode - 1] : [shows[state.show].line,'新的线索','风暴将至','另一条路','未解之谜','回到起点'][state.episode - 1];
}
function playerView() {
  return '<section class="player' + (state.controls ? '' : ' ui-hidden') + '"><img class="player-frame" src="' + art(state.show === 0 ? 'episode-0-' + (state.episode - 1 + (state.season === 2 ? 9 : 0)) : shows[state.show].image) + '" alt="播放画面示意"><div class="player-ui"><div class="player-shade"></div><div class="player-top"><p>' + shows[state.show].name + '</p><span class="badge">直接播放</span><time class="clock">' + new Date().toTimeString().slice(0,5) + '</time></div><div class="player-status"' + (state.paused ? '' : ' hidden') + '>' + icon('pause') + '已暂停</div><div class="player-controls"><p class="playing-meta">' + shows[state.show].name + ' · 第 ' + state.season + ' 季</p><div class="playing-title"><h1>第 ' + state.episode + ' 集 · ' + currentEpisodeName() + '</h1><span class="badge quality">4K UHD</span><span class="badge">Dolby Vision</span><span class="badge">DTS-HD 5.1</span></div><div class="timeline"><time id="elapsed">23:31</time><label class="seek"><input type="range" min="0" max="100" step="0.1" value="' + state.progress + '" aria-label="播放进度" style="background:linear-gradient(to right,#eee ' + state.progress + '%,#ffffff38 ' + state.progress + '%)"></label><time>56:00</time></div><div class="controls-row">' + button('toggle',icon(state.paused ? 'play' : 'pause'),'control play-toggle','aria-label="' + (state.paused ? '继续播放' : '暂停') + '"') + button('seek:-10','<span class="rewind">' + icon('rotate-ccw') + '<span>10</span></span>','control','aria-label="快退10秒"') + button('seek:10','<span class="rewind">' + icon('rotate-cw') + '<span>10</span></span>','control','aria-label="快进10秒"') + button('previous',icon('skip-back'),'control','aria-label="上一集"') + button('next',icon('skip-forward'),'control','aria-label="下一集"') + '<span class="controls-spacer"></span>' + button('panel:episodes',icon('list-video') + '选集','control') + button('panel:audio',icon('audio-lines') + '音轨','control','aria-haspopup="dialog"') + button('panel:subtitles',icon('captions') + '字幕','control','aria-haspopup="dialog"') + button('panel:speed',state.speed + '×','control','aria-label="倍速"') + button('diagnostics',icon('activity') + '播放诊断','control small','aria-pressed="' + state.diagnostics + '"') + button('hide',icon('chevron-down'),'control','aria-label="隐藏控制栏"') + '</div></div></div><div id="diagnostics" class="diagnostics"' + (state.diagnostics ? '' : ' hidden') + '><h3>播放诊断</h3>' + [['播放方式','直接播放'],['视频','HEVC · 3840 × 2160'],['动态范围','Dolby Vision'],['音频','DTS-HD MA · 5.1'],['码率','24.8 Mbps'],['缓冲','32.4 秒']].map(row => '<div class="diag-row"><span>' + row[0] + '</span><b>' + row[1] + '</b></div>').join('') + '</div></section>';
}
function searchResults() {
  const ids = shows.map((_,i) => i).filter(id => (shows[id].name + shows[id].english).toLowerCase().includes(state.query.toLowerCase()));
  return ids.length ? ids.map(id => card(id)).join('') : '<div class="empty">' + icon('search') + '没有找到相关作品</div>';
}
function searchView() {
  return '<section class="library search-page" aria-label="搜索结果"><div class="grid" id="search-results" aria-live="polite">' + searchResults() + '</div></section>';
}
function render() {
  clearTimeout(heroTimer);
  renderHeader();
  view.innerHTML = ({home:homeView,library:libraryView,detail:detailView,player:playerView,search:searchView})[state.page]();
  view.scrollTop = state.page === 'home' ? state.homeScroll : 0;
  header.classList.toggle('scrolled',view.scrollTop > 50 || state.page === 'library' || state.page === 'search');
  icons();
  if (state.page === 'player') syncProgress();
  const initialFocus = state.page === 'player' ? view.querySelector('[data-action="toggle"]') : state.page === 'search' ? header.querySelector('input') : state.page === 'library' ? view.querySelector('.filters .active') : view.querySelector('.primary');
  initialFocus.focus({preventScroll:true});
  history.replaceState(null,'','#' + state.page);
}
function navigate(page) {
  destinations.push({page:state.page,scroll:view.scrollTop,rails:[...view.querySelectorAll('.rail')].map(rail => rail.scrollLeft),focus:[...stage.querySelectorAll('button,input')].indexOf(document.activeElement)});
  if (state.page === 'home') state.homeScroll = view.scrollTop;
  state.page = page;
  render();
}
function goBack() {
  if (state.panel) {
    if (!panelParents.length) {closePanel();return;}
    const parent = panelParents.pop();
    showPanel(parent.panel);
    overlay.querySelector('[data-action="' + parent.focus + '"]').focus({preventScroll:true});
    return;
  }
  if (state.page === 'player' && state.controls) {action('hide');return;}
  if (destinations.length) {
    const previous = destinations.pop();
    state.page = previous.page;
    render();
    view.scrollTop = previous.scroll;
    view.querySelectorAll('.rail').forEach((rail,i) => rail.scrollLeft = previous.rails[i]);
    [...stage.querySelectorAll('button,input')][previous.focus].focus({preventScroll:true});
    return;
  }
  if (['home','library'].includes(state.page) && !document.activeElement.closest('.nav')) {
    view.scrollTop = 0;
    header.querySelector('.nav [aria-current]').focus({preventScroll:true});
    return;
  }
  if (state.page !== 'home') {state.page = 'home';state.homeScroll = 0;render();header.querySelector('.nav [aria-current]').focus({preventScroll:true});return;}
  history.back();
}
function openDetail(id) {
  state.returnPage = state.page;
  Object.assign(state,{show:id,season:1,episode:shows[id].episode});
  navigate('detail');
}
function startPlayer() {
  if (state.page === 'home') {state.show = state.hero;state.season = 1;state.episode = shows[state.show].episode;}
  Object.assign(state,{paused:false,controls:true,progress:shows[state.show].progress || 0});
  navigate('player');
  view.querySelector('[data-action="toggle"]').focus({preventScroll:true});
}
function option(action, title, subtitle, selected = false) {
  return button(action,'<span class="option-text"><strong>' + title + '</strong>' + (subtitle ? '<small>' + subtitle + '</small>' : '') + '</span><span class="chosen">' + icon('check') + '</span>','option' + (selected ? ' selected' : ''),'aria-pressed="' + selected + '"');
}
function panelBody() {
  if (state.panel === 'seasons') return '<div class="season-grid">' + Array.from({length:shows[state.show].seasons},(_,i) => button('season:' + (i+1),'<img src="' + art(state.show === 0 ? 'season-0-' + (i+1) : 'poster-' + state.show) + '" alt=""><span class="season-name">第 ' + (i+1) + ' 季</span><span class="season-selected">' + icon('check') + '</span>','season-poster' + (state.season === i+1 ? ' active' : ''),'aria-label="第 ' + (i+1) + ' 季" aria-pressed="' + (state.season === i+1) + '"')).join('') + '</div>';
  if (state.panel === 'audio') return '<p class="section-label">内置音轨</p>' + [['英语','DTS-HD MA · 5.1 · 默认'],['英语','AAC · 立体声'],['普通话','AAC · 立体声']].map((row,i) => option('audio:' + i,row[0],row[1],state.audio === i)).join('');
  if (state.panel === 'subtitles') return button('panel:subtitle-search',icon('search') + '在线搜索字幕' + icon('chevron-right'),'search-entry') + option('subtitle:0','关闭字幕','',state.subtitle === 0) + '<p class="section-label">内置字幕</p>' + option('subtitle:1','简体中文','SRT · 默认',state.subtitle === 1) + option('subtitle:2','繁體中文','SRT',state.subtitle === 2) + option('subtitle:3','English','SRT',state.subtitle === 3) + '<p class="section-label">本地字幕</p>' + option('subtitle:4','简体中文 / English','ASS · 双语精校',state.subtitle === 4) + (state.subtitle === 5 ? option('subtitle:5','简体中文 · 在线字幕','OpenSubtitles · SRT',true) : '');
  if (state.panel === 'speed') return [0.5,0.75,1,1.25,1.5,1.75,2].map(speed => option('speed:' + speed,speed === 1 ? '正常' : speed + '×','',state.speed === speed)).join('');
  if (state.panel === 'episodes') return '<div class="panel-tabs">' + Array.from({length:shows[state.show].seasons},(_,i) => button('panel-season:' + (i+1),'第 ' + (i+1) + ' 季','chip' + (state.season === i+1 ? ' active' : ''))).join('') + '</div>' + (state.show === 0 ? episodeNames[state.season-1] : ['第一集','第二集','第三集','第四集','第五集','第六集']).map((name,i) => option('panel-episode:' + (i+1),'第 ' + (i+1) + ' 集 · ' + name,'',state.episode === i+1)).join('');
  if (state.panel === 'subtitle-search') return '<form class="search-form" id="subtitle-search"><input id="subtitle-query" aria-label="字幕关键词" value="' + shows[state.show].name + ' S' + String(state.season).padStart(2,'0') + 'E' + String(state.episode).padStart(2,'0') + '">' + button('subtitle-search',icon('search'),'icon-btn','aria-label="搜索字幕" type="submit"') + '</form><div class="panel-tabs">' + ['OpenSubtitles','ASSRT'].map(source => button('source:' + source,source,'chip' + (state.source === source ? ' active' : ''))).join('') + '</div><div id="subtitle-results">' + subtitleResults() + '</div>';
  return '<div class="brand">' + brand + '</div><p class="section-label">账号</p>' + option('account','家庭媒体库','Jellyfin · 已连接') + '<p class="section-label">播放</p>' + button('setting:autoplay','<span class="option-text"><strong>自动播放下一集</strong></span><span class="setting-switch"></span>','option selected','aria-pressed="true"') + button('setting:original','<span class="option-text"><strong>优先原画</strong><small>不限码率</small></span><span class="setting-switch"></span>','option selected','aria-pressed="true"') + '<p class="section-label">外观</p>' + button('setting:motion','<span class="option-text"><strong>焦点动效</strong><small>跟随系统动画设置</small></span><span class="setting-switch"></span>','option selected','aria-pressed="true"') + '<p class="about">Joyfin · 影院界面预览<br>本地演示数据</p>';
}
function subtitleResults() {
  if (!state.subtitleResults) return '<p class="panel-note">搜索本集简体中文字幕</p>';
  return '<p class="section-label">简体中文 · 3 个结果</p>' + option('apply-subtitle','简体中文 · 精校版','SRT · WEB-DL · 单文件') + option('apply-subtitle','简中 / English 双语','ASS · WEB-DL · 单文件') + option('subtitle-package','第一季字幕合集','ZIP · 9 个文件');
}
function showPanel(name) {
  if (!state.panel) panelTrigger = document.activeElement;
  if (state.panel === 'subtitle-search' && name !== 'subtitle-search') {
    state.paused = searchResume;
    syncPlayer();
  }
  if (name === 'subtitle-search' && state.panel !== name) {
    searchResume = state.paused;
    state.paused = true;
    state.subtitleResults = false;
    syncPlayer();
  }
  state.panel = name;
  const titles = {seasons:'选择季度',audio:'音轨',subtitles:'字幕',speed:'播放速度',episodes:'选集',settings:'设置','subtitle-search':'在线字幕'};
  overlay.innerHTML = '<div class="side-backdrop" data-action="close-panel"></div><section class="side-panel" role="dialog" aria-modal="true" aria-labelledby="panel-title"><div class="side-head"><h2 id="panel-title">' + titles[name] + '</h2></div><div class="side-body">' + panelBody() + '</div></section>';
  header.inert = true;
  view.inert = true;
  icons();
  const selected = name === 'subtitle-search' ? overlay.querySelector('input') : overlay.querySelector('.season-poster.active') || overlay.querySelector('.option.selected') || overlay.querySelector('.search-entry') || overlay.querySelector('.side-body button');
  selected.focus({preventScroll:true});
  if (selected.offsetTop > 850) overlay.querySelector('.side-body').scrollTop = selected.offsetTop - 500;
}
function closePanel() {
  if (state.panel === 'subtitle-search') {
    state.paused = searchResume;
    syncPlayer();
  }
  state.panel = '';
  panelParents.length = 0;
  overlay.innerHTML = '';
  header.inert = false;
  view.inert = false;
  if (panelTrigger && panelTrigger.isConnected) panelTrigger.focus({preventScroll:true});
  if (state.page === 'player' && (!panelTrigger || !panelTrigger.isConnected)) view.querySelector('[data-action="toggle"]').focus({preventScroll:true});
}
function syncPlayer() {
  if (state.page !== 'player') return;
  view.querySelector('.player-status').hidden = !state.paused;
  const toggle = view.querySelector('[data-action="toggle"]');
  toggle.innerHTML = icon(state.paused ? 'play' : 'pause');
  toggle.setAttribute('aria-label',state.paused ? '继续播放' : '暂停');
  icons();
}
function syncProgress() {
  const input = view.querySelector('.seek input');
  input.value = state.progress;
  input.style.background = 'linear-gradient(to right,#eee ' + state.progress + '%,#ffffff38 ' + state.progress + '%)';
  const seconds = Math.round(56 * 60 * state.progress / 100);
  view.querySelector('#elapsed').textContent = Math.floor(seconds / 60) + ':' + String(seconds % 60).padStart(2,'0');
}
function previewHero(id) {
  if (state.page !== 'home' || state.hero === id) return;
  state.hero = id;
  view.querySelectorAll('.hero-image').forEach(img => img.classList.toggle('on',+img.dataset.hero === id));
  view.querySelector('#hero-copy').innerHTML = heroCopy(id);
  view.querySelectorAll('.hero-position span').forEach((dot,i) => dot.classList.toggle('on',i === id % 4));
  view.querySelector('.hero-position b').textContent = String(id % 4 + 1).padStart(2,'0') + ' / 04';
  icons();
}
function action(value, target) {
  const [name,arg] = value.split(':');
  if (name === 'home') {destinations.length = 0;state.homeScroll = 0;state.hero = 0;state.page = 'home';render();return;}
  if (name === 'library') {destinations.length = 0;Object.assign(state,{category:arg,filter:'全部',page:'library'});render();return;}
  if (name === 'detail') {openDetail(+arg);return;}
  if (name === 'play') {startPlayer();return;}
  if (name === 'back') {
    goBack();return;
  }
  if (name === 'filter') {state.filter = arg;render();view.querySelector('[data-action="filter:' + arg + '"]').focus({preventScroll:true});return;}
  if (name === 'sort') {state.sort = state.sort === '最近添加' ? '评分优先' : '最近添加';render();view.querySelector('[data-action="sort"]').focus({preventScroll:true});return;}
  if (name === 'season') {
    state.season = +arg;
    view.querySelector('#episodes-heading').textContent = '第 ' + state.season + ' 季 · 剧集';
    view.querySelector('.season-entry img').src = art(state.show === 0 ? 'season-0-' + state.season : 'poster-' + state.show);
    view.querySelector('.season-entry span').textContent = '第 ' + state.season + ' 季';
    view.querySelector('#episodes').innerHTML = episodesView();
    view.querySelector('#episodes').scrollLeft = 0;
    closePanel();
    icons();return;
  }
  if (name === 'episode') {state.episode = +arg;startPlayer();return;}
  if (name === 'save') {
    state.saved.has(state.show) ? state.saved.delete(state.show) : state.saved.add(state.show);
    target.innerHTML = icon(state.saved.has(state.show) ? 'check' : 'plus');
    target.setAttribute('aria-pressed',state.saved.has(state.show));
    target.setAttribute('aria-label',state.saved.has(state.show) ? '取消收藏' : '收藏');
    notify(state.saved.has(state.show) ? '已加入收藏' : '已取消收藏');icons();return;
  }
  if (name === 'search') {navigate('search');return;}
  if (name === 'submit-search' || name === 'subtitle-search') return;
  if (name === 'panel') {if (state.panel) panelParents.push({panel:state.panel,focus:value});showPanel(arg);return;}
  if (name === 'close-panel') {closePanel();return;}
  if (name === 'toggle') {state.paused = !state.paused;syncPlayer();return;}
  if (name === 'seek') {state.progress = Math.max(0,Math.min(100,state.progress + +arg / 33.6));syncProgress();return;}
  if (name === 'previous' || name === 'next') {
    const count = state.show === 0 ? episodeNames[state.season-1].length : 6;
    state.episode = Math.max(1,Math.min(count,state.episode + (name === 'next' ? 1 : -1)));
    state.progress = 0;render();view.querySelector('[data-action="' + name + '"]').focus({preventScroll:true});return;
  }
  if (name === 'hide') {state.controls = false;view.querySelector('.player').classList.add('ui-hidden');document.activeElement.blur();return;}
  if (name === 'audio' || name === 'subtitle' || name === 'speed') {state[name] = +arg;closePanel();if (name === 'speed') {view.querySelector('[data-action="panel:speed"]').textContent = state.speed + '×';}notify(name === 'audio' ? '音轨已切换' : name === 'subtitle' ? '字幕已切换' : '播放速度 ' + arg + '×');return;}
  if (name === 'diagnostics') {state.diagnostics = !state.diagnostics;view.querySelector('#diagnostics').hidden = !state.diagnostics;target.setAttribute('aria-pressed',state.diagnostics);return;}
  if (name === 'panel-season') {state.season = +arg;state.episode = 1;state.progress = 0;view.innerHTML = playerView();icons();showPanel('episodes');return;}
  if (name === 'panel-episode') {state.episode = +arg;state.progress = 0;closePanel();render();view.querySelector('[data-action="panel:episodes"]').focus({preventScroll:true});return;}
  if (name === 'source') {state.source = arg;state.subtitleResults = false;showPanel('subtitle-search');return;}
  if (name === 'apply-subtitle') {state.subtitle = 5;closePanel();notify('已应用在线字幕 · 本地演示');return;}
  if (name === 'subtitle-package') {overlay.querySelector('#subtitle-results').innerHTML = '<p class="section-label">推荐本集</p>' + option('apply-subtitle','S' + String(state.season).padStart(2,'0') + 'E' + String(state.episode).padStart(2,'0') + ' · 简体中文','SRT · 与当前集匹配') + button('all-subtitles','查看包内全部','chip');icons();return;}
  if (name === 'all-subtitles') {overlay.querySelector('#subtitle-results').innerHTML = '<p class="section-label">包内全部</p>' + episodeNames[0].map((_,i) => option('apply-subtitle','第 ' + (i+1) + ' 集 · 简体中文','SRT')).join('');icons();return;}
  if (name === 'setting') {target.classList.toggle('selected');target.setAttribute('aria-pressed',target.classList.contains('selected'));if (arg === 'motion') stage.classList.toggle('motion-off',!target.classList.contains('selected'));return;}
  if (name === 'account') notify('家庭媒体库 · 本地演示账号');
}
stage.addEventListener('click',event => {
  if (event.target.closest('input')) return;
  const target = event.target.closest('button[data-action],[data-action="close-panel"]');
  if (target) {action(target.dataset.action,target);return;}
  if (state.page === 'player' && !state.panel) {state.controls = !state.controls;view.querySelector('.player').classList.toggle('ui-hidden',!state.controls);}
});
stage.addEventListener('submit',event => {
  event.preventDefault();
  if (event.target.id === 'media-search') {
    state.query = header.querySelector('#media-query').value.trim();
    view.querySelector('#search-results').innerHTML = searchResults();
    icons();
    return;
  }
  state.subtitleResults = true;
  overlay.querySelector('#subtitle-results').innerHTML = subtitleResults();icons();
});
view.addEventListener('input',event => {
  if (event.target.matches('.seek input')) {state.progress = +event.target.value;syncProgress();}
});
view.addEventListener('scroll',() => header.classList.toggle('scrolled',view.scrollTop > 50 || ['library','search'].includes(state.page)));
view.addEventListener('pointerover',event => {
  const card = event.target.closest('.media-card[data-show]');
  if (!card || card.contains(event.relatedTarget)) return;
  card.focus({preventScroll:true});
  clearTimeout(heroTimer);
  heroTimer = setTimeout(() => previewHero(+card.dataset.show),240);
});
view.addEventListener('pointerout',event => {if (event.target.closest('.media-card')) clearTimeout(heroTimer);});
view.addEventListener('focusin',event => {
  if (!event.target.matches('.media-card')) return;
  if (event.target.dataset.show) previewHero(+event.target.dataset.show);
});
function focusElement(target) {
  target.focus({preventScroll:true});
  const rail = target.closest('.rail');
  if (rail) {
    const left = (target.getBoundingClientRect().left - rail.getBoundingClientRect().left) / (stage.getBoundingClientRect().width / 1920);
    if (left < 96) rail.scrollBy({left:left-116,behavior:reducedMotion.matches ? 'instant' : 'smooth'});
    if (left + target.offsetWidth * 1.08 > 1824) rail.scrollBy({left:left+target.offsetWidth*1.08-1824,behavior:reducedMotion.matches ? 'instant' : 'smooth'});
  }
  if (state.page === 'detail' && target.closest('.detail-hero')) {
    view.scrollTo({top:0,behavior:reducedMotion.matches ? 'instant' : 'smooth'});
    return;
  }
  const rect = target.getBoundingClientRect();
  const scale = stage.getBoundingClientRect().width / 1920;
  const bounds = stage.getBoundingClientRect();
  if (state.panel) {
    const body = overlay.querySelector('.side-body');
    const bodyRect = body.getBoundingClientRect();
    if (rect.bottom > bodyRect.bottom - 20 * scale) body.scrollTop += (rect.bottom - bodyRect.bottom) / scale + 40;
    if (rect.top < bodyRect.top) body.scrollTop -= (bodyRect.top - rect.top) / scale + 20;
    return;
  }
  if (state.page === 'player') return;
  if (rect.bottom > bounds.bottom - 54 * scale) view.scrollTo({top:view.scrollTop+(rect.bottom-bounds.bottom)/scale+80,behavior:reducedMotion.matches ? 'instant' : 'smooth'});
  if (rect.top < bounds.top + 140 * scale && view.contains(target)) view.scrollTo({top:Math.max(0,view.scrollTop+(rect.top-bounds.top)/scale-160),behavior:reducedMotion.matches ? 'instant' : 'smooth'});
}
function directional(key) {
  const scope = state.panel ? overlay : stage;
  const items = [...scope.querySelectorAll('button,input')].filter(el => !el.closest('[inert]') && el.getClientRects().length && getComputedStyle(el).visibility !== 'hidden');
  const current = document.activeElement;
  if (!items.includes(current)) {focusElement(items.find(el => el.matches('.primary')) || items[0]);return;}
  if (state.page === 'detail' && !state.panel) {
    if (key === 'ArrowDown' && current.closest('.detail-hero') && !current.closest('#episodes')) {
      focusElement(view.querySelector('#episodes button'));
      return;
    }
    if (key === 'ArrowUp' && current.closest('#episodes')) {focusElement(view.querySelector('[data-action="play"]'));return;}
    if (key === 'ArrowRight' && current.matches('[data-action="save"]')) {focusElement(view.querySelector('.season-entry'));return;}
    if (key === 'ArrowLeft' && current.matches('.season-entry')) {focusElement(view.querySelector('[data-action="save"]'));return;}
  }
  const rect = current.getBoundingClientRect();
  const horizontal = ['ArrowLeft','ArrowRight'].includes(key);
  const sign = ['ArrowLeft','ArrowUp'].includes(key) ? -1 : 1;
  const candidates = items.filter(el => el !== current).map(el => {
    const r = el.getBoundingClientRect();
    const dx = r.x+r.width/2-rect.x-rect.width/2;
    const dy = r.y+r.height/2-rect.y-rect.height/2;
    return {el,primary:(horizontal ? dx : dy)*sign,cross:Math.abs(horizontal ? dy : dx)};
  }).filter(item => item.primary > 5 && (!horizontal || !current.closest('.rail') || item.el.closest('.rail') === current.closest('.rail'))).sort((a,b) => (a.primary+a.cross*4)-(b.primary+b.cross*4));
  if (candidates.length) focusElement(candidates[0].el);
}
document.addEventListener('keydown',event => {
  if (['Escape','BrowserBack','GoBack'].includes(event.key) || event.key === 'Backspace' && document.activeElement.tagName !== 'INPUT') {event.preventDefault();if (!event.repeat) goBack();return;}
  if (event.key === ' ' && state.page === 'player' && !state.panel && document.activeElement.tagName !== 'INPUT') {event.preventDefault();state.paused = !state.paused;syncPlayer();return;}
  if (event.key === 'Enter' && state.page === 'player' && !state.controls) {event.preventDefault();state.paused = !state.paused;syncPlayer();return;}
  if (event.key === 'Tab' && state.panel) {
    const items = [...overlay.querySelectorAll('button,input')];
    const index = items.indexOf(document.activeElement);
    if (event.shiftKey && index === 0) {event.preventDefault();items.at(-1).focus();}
    if (!event.shiftKey && index === items.length - 1) {event.preventDefault();items[0].focus();}
    return;
  }
  if (!event.key.startsWith('Arrow')) return;
  if (document.activeElement.tagName === 'INPUT' && ['ArrowLeft','ArrowRight'].includes(event.key)) return;
  event.preventDefault();
  if (state.page === 'player' && !state.controls && !state.panel) {
    if (['ArrowLeft','ArrowRight'].includes(event.key)) {state.progress = Math.max(0,Math.min(100,state.progress+(event.key === 'ArrowLeft' ? -1 : 1)*10/33.6));syncProgress();return;}
    state.controls = true;view.querySelector('.player').classList.remove('ui-hidden');view.querySelector('[data-action="toggle"]').focus({preventScroll:true});return;
  }
  directional(event.key);
});
window.addEventListener('resize',fit);
const initialPage = location.hash.slice(1);
if (['home','library','detail','player','search'].includes(initialPage)) state.page = initialPage;
fit();render();
