"""Archive only catalogue NFO/artwork and public provenance, never credentials/media."""
import pathlib,shutil,json
from seed import managed
root=managed(pathlib.Path('D:/JellyfinTest/media/joyfin-seed-v1'))
destination=pathlib.Path(__file__).resolve().parent/'catalogue'
count=0
for library in ['电影','欧美剧','日番','国漫']:
 for path in (root/library).rglob('*'):
  if path.is_file() and path.suffix.lower() in ('.nfo','.jpg','.png') and path.name not in ('backdrop.jpg','landscape.jpg','logo.png'):
   target=destination/path.relative_to(root);target.parent.mkdir(parents=True,exist_ok=True)
   shutil.copyfile(path,target);count+=1
for name in ['metadata-report.json','public-metadata-sources.json','verification.json','image-refresh-report.json']:
 if (root/name).exists():shutil.copyfile(root/name,destination/name)
print(json.dumps({'archivedFiles':count,'directory':str(destination)}))
