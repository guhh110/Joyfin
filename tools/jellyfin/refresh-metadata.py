"""Refresh missing server metadata/images using configured providers. Never replaces videos."""
import json,pathlib
from seed import Server,managed
server=Server('http://127.0.0.1:8096')
root=managed(pathlib.Path('D:/JellyfinTest/media/joyfin-seed-v1'))
items=server.call('Items?Recursive=true&IncludeItemTypes=Movie,Series&Fields=Path,People,Overview&Limit=1000')['Items']
queued=[]
for item in items:
 if not pathlib.Path(item.get('Path','')).is_relative_to(root):continue
 server.call('Items/'+item['Id']+'/Refresh?MetadataRefreshMode=FullRefresh&ImageRefreshMode=FullRefresh&ReplaceAllMetadata=false&ReplaceAllImages=false','POST')
 queued.append({'id':item['Id'],'name':item['Name']})
print(json.dumps({'queued':len(queued)},ensure_ascii=False))
