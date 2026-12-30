"""Persist server-enriched metadata/artwork as NFO and files. No video fetching."""
import json, os, pathlib, urllib.request
from seed import Server, managed, nfo

def enrich(server,root):
    items=server.call('Users/'+server.user+'/Items?Recursive=true&IncludeItemTypes=Movie,Series&Fields=Path,Overview,People,Genres,ProviderIds,Taglines&Limit=1000')['Items']
    report=[]
    for item in items:
        path=pathlib.Path(item.get('Path',''))
        if not path.is_relative_to(root): continue
        item=server.call('Users/'+server.user+'/Items/'+item['Id'])
        folder=path.parent if item['Type']=='Movie' else path
        nfo_path=path.with_suffix('.nfo') if item['Type']=='Movie' else folder/'tvshow.nfo'
        if item.get('Overview'):
            nfo(nfo_path,'movie' if item['Type']=='Movie' else 'tvshow',{
                'title':item['Name'],'originaltitle':item.get('OriginalTitle'), 'year':item.get('ProductionYear'),
                'plot':item.get('Overview'),'rating':item.get('CommunityRating'),'tmdb':item.get('ProviderIds',{}).get('Tmdb'),
                'genres':item.get('Genres',[]),'actors':item.get('People',[])[:12]})
        for image_type,name in [('Primary','poster.jpg'),('Backdrop','fanart.jpg')]:
            if (folder/name).exists():continue
            try:
                url=server.url+'/Items/'+item['Id']+'/Images/'+image_type+'/0'
                req=urllib.request.Request(url,headers={'Authorization':'MediaBrowser Token="'+server.token+'"'})
                with urllib.request.urlopen(req,timeout=30) as response: (folder/name).write_bytes(response.read())
            except Exception: pass
        report.append({'id':item['Id'],'title':item['Name'],'overview':bool(item.get('Overview')),'poster':(folder/'poster.jpg').exists(),'backdrop':(folder/'fanart.jpg').exists(),'cast':len(item.get('People',[]))})
    (root/'metadata-report.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf-8')
    print(json.dumps({'titles':len(report),'overview':sum(x['overview'] for x in report),'poster':sum(x['poster'] for x in report),'cast':sum(x['cast']>0 for x in report)}),flush=True)

if __name__=='__main__': enrich(Server('http://127.0.0.1:8096'),managed(pathlib.Path('D:/JellyfinTest/media/joyfin-seed-v1')))
