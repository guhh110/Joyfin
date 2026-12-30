"""Configure only the explicitly authorized disposable Jellyfin test server."""
from seed import Server
import json,sys
server=Server('http://127.0.0.1:8096')
config=server.call('System/Configuration')
config['MinResumeDurationSeconds']=0
config['MinResumePct']=1
config['MaxResumePct']=95
server.call('System/Configuration','POST',config)
for library in server.call('Library/VirtualFolders'):
    if library['Name'] not in ['电影','欧美剧','日番','国漫']: continue
    options=library['LibraryOptions']
    online='--online' in sys.argv
    options.update({'EnableInternetProviders':online,'SaveLocalMetadata':True,'PreferredMetadataLanguage':'zh','MetadataCountryCode':'CN'})
    if not online:options['TypeOptions']=[{'Type':t,'MetadataFetchers':[],'ImageFetchers':[]} for t in ['Movie','Series','Season','Episode']]
    else:options['TypeOptions']=[]
    server.call('Library/VirtualFolders/LibraryOptions','POST',{'Id':library['ItemId'],'LibraryOptions':options})
print('Configured resume thresholds and metadata providers for test libraries. Online:', '--online' in sys.argv)
