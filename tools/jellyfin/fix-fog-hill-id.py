"""Correct a verified seed metadata mapping without renaming stable fixture paths."""
import pathlib,xml.etree.ElementTree as ET
from seed import Server,managed
root=managed(pathlib.Path('D:/JellyfinTest/media/joyfin-seed-v1'))
server=Server('http://127.0.0.1:8096')
items=server.call('Items?Recursive=true&IncludeItemTypes=Series&Fields=Path,ProviderIds&Limit=1000')['Items']
item=next(x for x in items if 'Fog Hill of Five Elements (2020)' in x.get('Path',''))
path=pathlib.Path(item['Path'])/'tvshow.nfo'
tree=ET.parse(path)
for entry in tree.getroot().findall('uniqueid'):
 if entry.get('type')=='tmdb':entry.text='102788'
tree.write(path,encoding='utf-8',xml_declaration=True)
full=server.call('Items/'+item['Id'])
full.setdefault('ProviderIds',{})['Tmdb']='102788'
server.call('Items/'+item['Id'],'POST',full)
server.call('Items/'+item['Id']+'/Refresh?MetadataRefreshMode=FullRefresh&ImageRefreshMode=FullRefresh&ReplaceAllMetadata=false&ReplaceAllImages=false','POST')
print('Corrected Fog Hill of Five Elements TMDb ID to 102788; stable files untouched.')
