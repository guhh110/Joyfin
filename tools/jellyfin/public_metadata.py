"""Fill missing catalogue descriptions/posters using Wikipedia's public summary API.
Sources are recorded. Never downloads film footage or music.
"""
import json,pathlib,time,urllib.request,urllib.parse,urllib.error,xml.etree.ElementTree as ET
from seed import MOVIES,SHOWS,nfo,managed
ROOT=managed(pathlib.Path('D:/JellyfinTest/media/joyfin-seed-v1'))
PAGES={
278:'The Shawshank Redemption',238:'The Godfather',155:'The Dark Knight',389:'12 Angry Men (1957 film)',424:"Schindler's List",122:'The Lord of the Rings: The Return of the King',680:'Pulp Fiction',120:'The Lord of the Rings: The Fellowship of the Ring',429:'The Good, the Bad and the Ugly',13:'Forrest Gump',550:'Fight Club',27205:'Inception',157336:'Interstellar (film)',603:'The Matrix',769:'Goodfellas',510:"One Flew Over the Cuckoo's Nest (film)",346:'Seven Samurai',807:'Seven (1995 film)',1585:"It's a Wonderful Life",274:'The Silence of the Lambs (film)',857:'Saving Private Ryan',129:'Spirited Away',637:'Life Is Beautiful',496243:'Parasite (2019 film)',10681:'WALL-E',37165:'The Truman Show',8587:'The Lion King',354912:'Coco (2017 film)',120467:'The Grand Budapest Hotel',244786:'Whiplash (2014 film)',335984:'Blade Runner 2049',438631:'Dune (2021 film)',
95396:'Severance (TV series)',125988:'Silo (TV series)',100088:'The Last of Us (TV series)',136315:'The Bear (TV series)',95480:'Slow Horses',70523:'Dark (TV series)',87917:'For All Mankind (TV series)',1396:'Breaking Bad',60059:'Better Call Saul',87108:'Chernobyl (miniseries)',1429:'Attack on Titan (TV series)',209867:'Frieren',120089:'Spy × Family',85937:'Demon Slayer: Kimetsu no Yaiba',31911:'Fullmetal Alchemist: Brotherhood',94609:'Ling Cage',124364:'Link Click',106375:'Fog Hill of Five Elements',73263:'The Legend of Luo Xiaohei',79141:'Scissor Seven'}

def fetch(url):
 req=urllib.request.Request(url,headers={'User-Agent':'JoyfinTesting/0.2 (local development catalogue)'})
 with urllib.request.urlopen(req,timeout=20) as response:return response.read()
def one(entry):
 title,original,year,tmdb,*library=entry
 folder=ROOT/(library[0] if library else '电影')/f'{original} ({year})'
 path=folder/'tvshow.nfo' if library else folder/f'movie-{tmdb}.nfo'
 try:
  url='https://en.wikipedia.org/api/rest_v1/page/summary/'+urllib.parse.quote(PAGES[tmdb],safe='')
  info=json.loads(fetch(url)); tree=ET.parse(path); node=tree.getroot()
  if node.find('plot') is None:
   # Short factual description avoids copying article prose into the fixture.
   ET.SubElement(node,'plot').text=info.get('description',title)
  ET.SubElement(node,'website').text=info.get('content_urls',{}).get('desktop',{}).get('page',url)
  tree.write(path,encoding='utf-8',xml_declaration=True)
  image=info.get('thumbnail',{}).get('source')
  if image and not (folder/'poster.jpg').exists():(folder/'poster.jpg').write_bytes(fetch(image))
  return {'tmdb':tmdb,'title':title,'source':url,'poster':(folder/'poster.jpg').exists(),'ok':True}
 except Exception as error:return {'tmdb':tmdb,'title':title,'ok':False,'error':str(error)}
if __name__=='__main__':
 report=ROOT/'public-metadata-sources.json'
 result=json.loads(report.read_text(encoding='utf-8')) if report.exists() else []
 completed={x['tmdb'] for x in result if x['ok']}
 result=[x for x in result if x['ok']]
 for entry in MOVIES+SHOWS:
  if entry[3] in completed: continue
  row=one(entry);result.append(row)
  if not row['ok'] and '429' in row['error']:
   print('Rate limited; stop and retry later.');break
  time.sleep(3)
 (ROOT/'public-metadata-sources.json').write_text(json.dumps(result,ensure_ascii=False,indent=2),encoding='utf-8')
 print(json.dumps({'titles':len(result),'success':sum(x['ok'] for x in result),'failures':[x for x in result if not x['ok']]},ensure_ascii=False))
