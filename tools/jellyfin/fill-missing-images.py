"""Use configured Jellyfin providers to download only missing real catalogue images."""
import json,pathlib,urllib.parse
from seed import Server,managed
server=Server('http://127.0.0.1:8096')
root=managed(pathlib.Path('D:/JellyfinTest/media/joyfin-seed-v1'))
items=server.call('Items?Recursive=true&IncludeItemTypes=Movie,Series&Fields=Path&Limit=1000')['Items']
results=[]
for item in items:
 if not pathlib.Path(item.get('Path','')).is_relative_to(root):continue
 for kind in ['Primary','Backdrop']:
  if kind=='Primary' and item.get('ImageTags',{}).get('Primary'):continue
  if kind=='Backdrop' and item.get('BackdropImageTags'):continue
  try:
   remote=server.call('Items/'+item['Id']+'/RemoteImages?'+urllib.parse.urlencode({'Type':kind,'IncludeAllLanguages':'true','Limit':5}))
   candidates=remote.get('Images',[])
   if not candidates:results.append({'item':item['Name'],'type':kind,'result':'no remote image'});continue
   selected=next((x for x in candidates if x.get('Language')=='zh'),candidates[0])
   server.call('Items/'+item['Id']+'/RemoteImages/Download?'+urllib.parse.urlencode({'Type':kind,'ImageUrl':selected['Url']}),'POST')
   results.append({'item':item['Name'],'type':kind,'result':'downloaded','provider':selected.get('ProviderName')})
  except Exception as error:results.append({'item':item['Name'],'type':kind,'result':str(error)})
(root/'image-refresh-report.json').write_text(json.dumps(results,ensure_ascii=False,indent=2),encoding='utf-8')
print(json.dumps({'downloaded':sum(x['result']=='downloaded' for x in results),'failed':[x for x in results if x['result']!='downloaded']},ensure_ascii=False))
