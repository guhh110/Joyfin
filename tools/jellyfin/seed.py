"""Repeatable Joyfin fixtures: real catalogue metadata, synthetic video only."""
import argparse, json, os, pathlib, shutil, subprocess, urllib.request, urllib.parse, xml.etree.ElementTree as ET

MOVIES = [
 ('肖申克的救赎','The Shawshank Redemption',1994,278),('教父','The Godfather',1972,238),
 ('黑暗骑士','The Dark Knight',2008,155),('十二怒汉','12 Angry Men',1957,389),
 ('辛德勒的名单','Schindler’s List',1993,424),('指环王：王者无敌','The Return of the King',2003,122),
 ('低俗小说','Pulp Fiction',1994,680),('指环王：护戒使者','The Fellowship of the Ring',2001,120),
 ('黄金三镖客','The Good the Bad and the Ugly',1966,429),('阿甘正传','Forrest Gump',1994,13),
 ('搏击俱乐部','Fight Club',1999,550),('盗梦空间','Inception',2010,27205),
 ('星际穿越','Interstellar',2014,157336),('黑客帝国','The Matrix',1999,603),
 ('好家伙','Goodfellas',1990,769),('飞越疯人院','One Flew Over the Cuckoo’s Nest',1975,510),
 ('七武士','Seven Samurai',1954,346),('七宗罪','Se7en',1995,807),
 ('生活多美好','It’s a Wonderful Life',1946,1585),('沉默的羔羊','The Silence of the Lambs',1991,274),
 ('拯救大兵瑞恩','Saving Private Ryan',1998,857),('千与千寻','Spirited Away',2001,129),
 ('美丽人生','Life Is Beautiful',1997,637),('寄生虫','Parasite',2019,496243),
 ('机器人总动员','WALL-E',2008,10681),('楚门的世界','The Truman Show',1998,37165),
 ('狮子王','The Lion King',1994,8587),('寻梦环游记','Coco',2017,354912),
 ('布达佩斯大饭店','The Grand Budapest Hotel',2014,120467),('爆裂鼓手','Whiplash',2014,244786),
 ('银翼杀手2049','Blade Runner 2049',2017,335984),('沙丘','Dune',2021,438631),
]
SHOWS = [
 ('人生切割术','Severance',2022,95396,'欧美剧'),('羊毛战记','Silo',2023,125988,'欧美剧'),
 ('最后生还者','The Last of Us',2023,100088,'欧美剧'),('熊家餐馆','The Bear',2022,136315,'欧美剧'),
 ('流人','Slow Horses',2022,95480,'欧美剧'),('暗黑','Dark',2017,70523,'欧美剧'),
 ('为全人类','For All Mankind',2019,87917,'欧美剧'),('绝命毒师','Breaking Bad',2008,1396,'欧美剧'),
 ('风骚律师','Better Call Saul',2015,60059,'欧美剧'),('切尔诺贝利','Chernobyl',2019,87108,'欧美剧'),
 ('进击的巨人','Attack on Titan',2013,1429,'日番'),('葬送的芙莉莲','Frieren Beyond Journey’s End',2023,209867,'日番'),
 ('间谍过家家','SPY x FAMILY',2022,120089,'日番'),('鬼灭之刃','Demon Slayer',2019,85937,'日番'),
 ('钢之炼金术师FA','Fullmetal Alchemist Brotherhood',2009,31911,'日番'),
 ('灵笼','Ling Cage',2019,94609,'国漫'),('时光代理人','Link Click',2021,124364,'国漫'),
 ('雾山五行','Fog Hill of Five Elements',2020,106375,'国漫'),('罗小黑战记','The Legend of Luo Xiaohei',2011,73263,'国漫'),
 ('伍六七','Scissor Seven',2018,79141,'国漫'),
]

class Server:
 def __init__(self,url):
  self.url=url.rstrip('/'); self.token=None
  result=self.call('Users/AuthenticateByName','POST',{'Username':os.environ.get('JOYFIN_USER','guhh'),'Pw':os.environ['JOYFIN_PASSWORD']})
  self.token=result['AccessToken']; self.user=result['User']['Id']
 def call(self,path,method='GET',body=None):
  path=urllib.parse.quote(path,safe='/?=&,:%')
  headers={'Authorization':'MediaBrowser Client="Joyfin Seeds", Device="Windows", DeviceId="joyfin-seed-v1", Version="1"'}
  if self.token: headers['Authorization']+=', Token="'+self.token+'"'
  if body is not None: headers['Content-Type']='application/json'
  req=urllib.request.Request(self.url+'/'+path,data=json.dumps(body).encode() if body is not None else None,headers=headers,method=method)
  with urllib.request.urlopen(req,timeout=90) as r:
   data=r.read(); return json.loads(data) if data else None

def run(args):
 result=subprocess.run([str(x) for x in args],capture_output=True,text=True,encoding='utf-8',errors='replace')
 if result.returncode: raise RuntimeError(result.stderr[-1500:])
 return result.stdout
def nfo(path,kind,values):
 root=ET.Element(kind)
 for key,value in values.items():
  if value is None: continue
  if key=='tmdb': ET.SubElement(root,'uniqueid',type='tmdb',default='true').text=str(102788 if value==106375 else value)
  elif key=='actors':
   for person in value:
    a=ET.SubElement(root,'actor'); ET.SubElement(a,'name').text=person['Name']; ET.SubElement(a,'role').text=person.get('Role','')
  elif key=='genres':
   for genre in value: ET.SubElement(root,'genre').text=genre
  else: ET.SubElement(root,key).text=str(value)
 ET.SubElement(root,'tag').text='Joyfin synthetic test video'
 ET.ElementTree(root).write(path,encoding='utf-8',xml_declaration=True)
def probe(path): return json.loads(run(['ffprobe','-v','error','-show_streams','-show_format','-of','json',path]))
def managed(root):
 root=root.resolve()
 if root.name!='joyfin-seed-v1' or not (root/'.joyfin-seed').exists(): raise ValueError('Not a marked Joyfin seed directory')
 return root

def generate(root):
 root.mkdir(parents=True,exist_ok=True); (root/'.joyfin-seed').write_text('1')
 archive=pathlib.Path(__file__).resolve().parent/'catalogue'
 if archive.exists():
  for path in archive.rglob('*'):
   if path.is_file() and path.suffix.lower() in ('.nfo','.jpg','.png'):
    target=root/path.relative_to(archive)
    if not target.exists():target.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(path,target)
 templates=root/'templates'; templates.mkdir(exist_ok=True); manifest=[]
 specs={'720':('1280x720','libx264',60,1),'1080':('1920x1080','libx264',60,1),
        'hevc':('1280x720','libx265',60,1),'4k':('3840x2160','libx264',60,1),
        'dual':('1280x720','libx264',60,2),'silent':('1280x720','libx264',60,0),'long':('1280x720','libx264',720,1)}
 subtitle=templates/'embedded.srt'
 subtitle.write_text('1\n00:00:01,000 --> 00:00:09,000\n合成测试字幕 · 中文\n\n2\n00:00:20,200 --> 00:00:28,800\n字幕切换与时间同步\n',encoding='utf-8')
 font='C\\:/Windows/Fonts/msyh.ttc'
 for key,(size,codec,seconds,audio) in specs.items():
  out=templates/(key+'.mkv')
  if out.exists(): continue
  args=['ffmpeg','-y','-v','error','-f','lavfi','-i',f'color=c=0x172c42:s={size}:r=5:d={seconds}']
  for j in range(audio): args+=['-f','lavfi','-i',f'anullsrc=r=48000:cl=stereo:d={seconds}']
  args+=['-i',subtitle,'-map','0:v']
  for j in range(audio): args+=['-map',f'{j+1}:a']
  args+=['-map',f'{audio+1}:s','-vf',f"drawtext=fontfile='{font}':text='JOYFIN SYNTHETIC TEST':fontsize=38:fontcolor=white:x=40:y=80,drawtext=fontfile='{font}':text='%{{pts\\:hms}}':fontsize=50:fontcolor=white:x=40:y=160",'-c:v',codec,'-preset','ultrafast','-crf','32','-pix_fmt','yuv420p','-c:a','aac','-b:a','32k','-c:s','srt','-metadata:s:s:0','language=zho','-t',seconds]
  if codec=='libx265': args+=['-x265-params','log-level=error:pools=2']
  run(args+[out]); print('template',key,flush=True)
 def clip(folder,label,key,kind,meta,seed_id):
  folder.mkdir(parents=True,exist_ok=True); file=folder/(seed_id+'.mkv')
  if not file.exists():
   text=folder/'label.txt'; text.write_text(label,encoding='utf-8')
   textpath=str(text).replace('\\','/').replace(':','\\:')
   codec='libx265' if key=='hevc' else 'libx264'
   cmd=['ffmpeg','-y','-v','error','-i',templates/(key+'.mkv'),'-map','0','-vf',f"drawtext=fontfile='{font}':textfile='{textpath}':fontsize=30:fontcolor=white:x=40:y=240",'-c:v',codec,'-preset','ultrafast','-crf','32','-c:a','copy','-c:s','copy']
   if codec=='libx265': cmd+=['-x265-params','log-level=error:pools=2']
   run(cmd+[file])
  if not file.with_suffix('.nfo').exists(): nfo(file.with_suffix('.nfo'),kind,meta)
  if key in ('dual','long'):
   file.with_suffix('.zh.srt').write_text(subtitle.read_text(encoding='utf-8'),encoding='utf-8')
   file.with_suffix('.en.srt').write_text('1\n00:00:01,000 --> 00:00:09,000\nSynthetic test subtitle\n',encoding='utf-8')
   file.with_suffix('.zh.ass').write_text('[Script Info]\nScriptType: v4.00+\nPlayResX: 1280\nPlayResY: 720\n[V4+ Styles]\nFormat: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, OutlineColour, BackColour, Bold, Italic, Underline, StrikeOut, ScaleX, ScaleY, Spacing, Angle, BorderStyle, Outline, Shadow, Alignment, MarginL, MarginR, MarginV, Encoding\nStyle: Default,Arial,36,&H00FFFFFF,&H000000FF,&H00000000,&H80000000,0,0,0,0,100,100,0,0,1,2,0,2,20,20,32,1\n[Events]\nFormat: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text\nDialogue: 0,0:00:01.00,0:00:09.00,Default,,0,0,0,,ASS 测试字幕\n',encoding='utf-8')
  manifest.append({'seedId':seed_id,'path':str(file),'title':label,'template':key,'synthetic':True})
 for i,(title,original,year,tmdb) in enumerate(MOVIES):
  key=['long','dual','silent','hevc','4k','1080'][i] if i<6 else '720'
  folder=root/'电影'/f'{original} ({year})'
  clip(folder,title,key,'movie',{'title':title,'originaltitle':original,'year':year,'tmdb':tmdb},f'movie-{tmdb}')
  print('movie',i+1,flush=True)
 for i,(title,original,year,tmdb,library) in enumerate(SHOWS):
  folder=root/library/f'{original} ({year})'; folder.mkdir(parents=True,exist_ok=True)
  if not (folder/'tvshow.nfo').exists(): nfo(folder/'tvshow.nfo','tvshow',{'title':title,'originaltitle':original,'year':year,'tmdb':tmdb})
  seasons,episodes=(4,12) if i==0 else (2,6)
  for season in range(1,seasons+1):
   for ep in range(1,episodes+1):
    key='long' if i==0 and ep==1 else ('dual' if ep==2 else '720')
    clip(folder/f'Season {season:02}',f'{title} S{season:02}E{ep:02}',key,'episodedetails',{'title':f'{title} S{season:02}E{ep:02}','season':season,'episode':ep},f'tv-{tmdb}-S{season:02}E{ep:02}')
  print('series',i+1,flush=True)
 (root/'manifest.json').write_text(json.dumps(manifest,ensure_ascii=False,indent=2),encoding='utf-8')
 print('generated',len(manifest),flush=True)

def import_library(server,root):
 folders=server.call('Library/VirtualFolders')
 for name in ['电影','欧美剧','日番','国漫']:
  path=str(root/name); existing=next((x for x in folders if x['Name']==name),None)
  if existing and path in existing.get('Locations',[]): continue
  if existing:
   server.call('Library/VirtualFolders/Paths?'+urllib.parse.urlencode({'Name':name,'RefreshLibrary':'false'}),'POST',{'Name':name,'Path':path})
  else:
   server.call('Library/VirtualFolders?'+urllib.parse.urlencode({'Name':name,'CollectionType':'movies' if name=='电影' else 'tvshows','RefreshLibrary':'false'}),'POST',{'LibraryOptions':{'PathInfos':[{'Path':path}],'EnableRealtimeMonitor':False,'EnableInternetProviders':False,'PreferredMetadataLanguage':'zh','MetadataCountryCode':'CN','SaveLocalMetadata':True}})
 server.call('Library/Refresh','POST'); print('scan requested',flush=True)

def validate(root,decode=False):
 manifest=json.loads((managed(root)/'manifest.json').read_text(encoding='utf-8')); failures=[]
 for item in manifest:
  try:
   info=probe(item['path']); assert any(s['codec_type']=='video' for s in info['streams']); assert float(info['format']['duration'])>=59
   if decode: run(['ffmpeg','-v','error','-i',item['path'],'-map','0:v','-f','null','-'])
  except Exception as error: failures.append({'seedId':item['seedId'],'error':str(error)})
 report={'files':len(manifest),'failures':failures,'fullDecode':decode}
 (root/'verification.json').write_text(json.dumps(report,indent=2),encoding='utf-8'); print(json.dumps(report),flush=True)
 if failures: raise RuntimeError('Fixture validation failed')

def user_state(server):
 result=server.call('Users/'+server.user+'/Items?Recursive=true&IncludeItemTypes=Movie,Episode&Fields=Path,MediaSources&Limit=1000')['Items']
 items=[x for x in result if 'joyfin-seed-v1' in x.get('Path','')]
 longs=sorted(items,key=lambda x:x.get('RunTimeTicks',0),reverse=True)
 for i,item in enumerate(longs[:8]):
  server.call('Users/'+server.user+'/FavoriteItems/'+item['Id'],'POST')
  duration=item.get('RunTimeTicks',600000000)
  server.call('UserItems/'+item['Id']+'/UserData?UserId='+server.user,'POST',{'PlaybackPositionTicks':int(duration*(.85 if i==7 else .35)),'Played':False,'IsFavorite':True,'PlayCount':1,'LastPlayedDate':'2026-12-30T12:00:00Z'})
 for item in longs[8:12]: server.call('Users/'+server.user+'/PlayedItems/'+item['Id'],'POST')
 counts=server.call('Items/Counts?UserId='+server.user); resume=server.call('Users/'+server.user+'/Items/Resume?Limit=20')
 print(json.dumps({'counts':counts,'seedItems':len(items),'resumeCount':resume['TotalRecordCount']},ensure_ascii=False),flush=True)

if __name__=='__main__':
 parser=argparse.ArgumentParser(); parser.add_argument('action',choices=['generate','import','verify','decode','user-state','reset']); parser.add_argument('--root',type=pathlib.Path,default=pathlib.Path('D:/JellyfinTest/media/joyfin-seed-v1')); parser.add_argument('--server',default='http://127.0.0.1:8096'); args=parser.parse_args()
 if args.action=='generate': generate(args.root)
 elif args.action in ('verify','decode'): validate(args.root,args.action=='decode')
 elif args.action=='reset': shutil.rmtree(managed(args.root))
 elif args.action=='import': import_library(Server(args.server),managed(args.root))
 elif args.action=='user-state': user_state(Server(args.server))
