// Reuse the exact Lucide geometry supplied with the prototype; no new icon dependency.
const fs = require('node:fs');
const icons = require('../Joyfin-TV-Prototype/assets/lucide.min.js').icons;
const names = {play:'Play',pause:'Pause',info:'Info',plus:'Plus',check:'Check',search:'Search',settings:'Settings2',down:'ChevronDown',previous:'SkipBack',next:'SkipForward',rewind:'RotateCcw',forward:'RotateCw',episodes:'ListVideo',audio:'AudioLines',subtitles:'Captions',diagnostics:'Activity',sort:'ArrowDownWideNarrow',star:'Star'};
const escape = s => String(s).replaceAll('&','&amp;').replaceAll('"','&quot;');
for (const [name,key] of Object.entries(names)) {
 const fill=name==='play'||name==='pause'||name==='star';
 let paths=icons[key].map(([tag,a])=>{
  let d=a.d;
  if(tag==='line')d='M'+a.x1+','+a.y1+' L'+a.x2+','+a.y2;
  if(tag==='polyline'||tag==='polygon')d='M'+a.points.trim().replaceAll(' ',' L')+(tag==='polygon'?' Z':'');
  if(tag==='circle')d='M'+(+a.cx-a.r)+','+a.cy+' a'+a.r+','+a.r+' 0,1 0 '+(2*a.r)+',0 a'+a.r+','+a.r+' 0,1 0 '+(-2*a.r)+',0';
  if(tag==='rect') { const x=+a.x,y=+a.y,w=+a.width,h=+a.height,r=+(a.rx||0);d='M'+(x+r)+','+y+' H'+(x+w-r)+' Q'+(x+w)+','+y+' '+(x+w)+','+(y+r)+' V'+(y+h-r)+' Q'+(x+w)+','+(y+h)+' '+(x+w-r)+','+(y+h)+' H'+(x+r)+' Q'+x+','+(y+h)+' '+x+','+(y+h-r)+' V'+(y+r)+' Q'+x+','+y+' '+(x+r)+','+y+' Z'; }
  if(!d)throw Error('Unsupported '+tag);
  return '    <path android:pathData="'+escape(d)+'" android:fillColor="'+(fill?'#FFFFFFFF':'@android:color/transparent')+'" android:strokeColor="'+(fill?'@android:color/transparent':'#FFFFFFFF')+'" android:strokeWidth="1.7" android:strokeLineCap="round" android:strokeLineJoin="round" />';
 }).join('\n');
 fs.writeFileSync('app/src/main/res/drawable/ic_cinema_'+name+'.xml','<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24">\n'+paths+'\n</vector>\n');
}
