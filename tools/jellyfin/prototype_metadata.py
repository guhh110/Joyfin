"""Use user-provided prototype art only for the corresponding series fixtures."""
import pathlib,json,shutil,xml.etree.ElementTree as ET
from seed import SHOWS,managed
ROOT=managed(pathlib.Path('D:/JellyfinTest/media/joyfin-seed-v1'))
ASSETS=pathlib.Path(__file__).resolve().parents[2]/'Joyfin-TV-Prototype/assets'
DETAILS=[
 ('工作与生活之间，藏着另一个你。','马克接受了“切割”手术，将工作与生活的记忆彻底分离。当一位神秘同事出现在工作之外，他开始怀疑这份看似完美的平衡。',8.7),
 ('地下之外，世界究竟是什么模样？','在一个危机四伏的未来，人类生活在地下深处的巨大筒仓里。工程师朱丽叶循着线索，追查这座封闭世界不允许被问起的秘密。',8.2),
 ('在世界尽头，找到彼此。','文明崩塌二十年后，乔尔接下护送少女艾莉穿越隔离区的任务。一段横跨荒野与废墟的旅程，让两个孤独的灵魂建立起难以割舍的羁绊。',9.0),
 ('每一道菜，都是一次重新开始。','年轻厨师卡米回到芝加哥，接手家族留下的三明治店。他与个性鲜明的厨房伙伴，在忙乱的日常中寻找重新开始的可能。',8.6),
 ('被遗忘的特工，从不按常理出牌。','一群被情报机构边缘化的特工，在杰克逊·兰姆的带领下处理无人问津的任务。一场意外危机，让这支不被期待的团队重新走到风暴中心。',8.5),
 ('终点，也是起点。','一名孩子的失踪打破了温登小镇的平静。四个家庭的秘密与命运交错，过去、现在与未来之间的界线逐渐变得模糊。',8.9),
 ('如果太空竞赛从未结束。','宇航员、工程师与他们的家人，在另一条历史轨迹上不断挑战边界，也承担探索带来的代价。',8.6),
]
def set_text(node,key,text):
 element=node.find(key)
 if element is None:element=ET.SubElement(node,key)
 element.text=str(text)
for index,(entry,detail) in enumerate(zip(SHOWS,DETAILS)):
 title,original,year,tmdb,library=entry
 folder=ROOT/library/f'{original} ({year})'
 tree=ET.parse(folder/'tvshow.nfo');node=tree.getroot()
 for key,value in [('title',title),('originaltitle',original),('tagline',detail[0]),('plot',detail[1]),('rating',detail[2])]:set_text(node,key,value)
 art_index={5:5,6:6}.get(index,index)
 backdrop=ASSETS/('episode-0-14.jpg' if index==0 else f'episode-{art_index}-0.jpg')
 shutil.copyfile(ASSETS/f'poster-{art_index}.jpg',folder/'poster.jpg')
 shutil.copyfile(backdrop,folder/'fanart.jpg')
 if index==0:
  for old in node.findall('actor'):node.remove(old)
  for i,(name,role) in enumerate([('Adam Scott','马克'),('Tramell Tillman','米尔奇克'),('Britt Lower','赫莉'),('Zach Cherry','迪伦')]):
   person=ET.SubElement(node,'actor');ET.SubElement(person,'name').text=name;ET.SubElement(person,'role').text=role
   local=folder/f'person-{i}.jpg';shutil.copyfile(ASSETS/f'person-{i}.jpg',local);ET.SubElement(person,'thumb').text=str(local)
 tree.write(folder/'tvshow.nfo',encoding='utf-8',xml_declaration=True)
 for season in folder.glob('Season *'):
  number=int(season.name.split()[-1]);source=ASSETS/f'season-0-{number}.jpg' if index==0 and number<=2 else folder/'poster.jpg'
  shutil.copyfile(source,season/'poster.jpg')
  for episode in season.glob('*.mkv'):
   ep=int(episode.stem.split('E')[-1]);source=ASSETS/f'episode-0-{ep-1+(9 if number==2 else 0)}.jpg' if index==0 and number<=2 and ep<=9 else backdrop
   shutil.copyfile(source,episode.with_name(episode.stem+'-thumb.jpg'))
print('Applied user-provided prototype metadata/artwork to seven corresponding series.')
