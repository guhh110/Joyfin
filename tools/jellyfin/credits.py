"""Small factual credit/genre fixture, independent of network scraping.
Credits name the real work; video content remains explicitly synthetic.
"""
import pathlib,xml.etree.ElementTree as ET
from seed import MOVIES,SHOWS,managed
ROOT=managed(pathlib.Path('D:/JellyfinTest/media/joyfin-seed-v1'))
CREDITS={
278:('剧情','Tim Robbins|Morgan Freeman'),238:('犯罪','Marlon Brando|Al Pacino'),155:('动作','Christian Bale|Heath Ledger'),389:('剧情','Henry Fonda|Lee J. Cobb'),424:('历史','Liam Neeson|Ralph Fiennes'),122:('奇幻','Elijah Wood|Viggo Mortensen'),680:('犯罪','John Travolta|Samuel L. Jackson'),120:('奇幻','Elijah Wood|Ian McKellen'),429:('西部','Clint Eastwood|Eli Wallach'),13:('剧情','Tom Hanks|Robin Wright'),550:('剧情','Brad Pitt|Edward Norton'),27205:('科幻','Leonardo DiCaprio|Joseph Gordon-Levitt'),157336:('科幻','Matthew McConaughey|Anne Hathaway'),603:('科幻','Keanu Reeves|Carrie-Anne Moss'),769:('犯罪','Robert De Niro|Ray Liotta'),510:('剧情','Jack Nicholson|Louise Fletcher'),346:('动作','Toshiro Mifune|Takashi Shimura'),807:('犯罪','Brad Pitt|Morgan Freeman'),1585:('剧情','James Stewart|Donna Reed'),274:('惊悚','Jodie Foster|Anthony Hopkins'),857:('战争','Tom Hanks|Matt Damon'),129:('动画','Rumi Hiiragi|Miyu Irino'),637:('剧情','Roberto Benigni|Nicoletta Braschi'),496243:('惊悚','Song Kang-ho|Lee Sun-kyun'),10681:('动画','Ben Burtt|Elissa Knight'),37165:('剧情','Jim Carrey|Laura Linney'),8587:('动画','Matthew Broderick|James Earl Jones'),354912:('动画','Anthony Gonzalez|Gael García Bernal'),120467:('喜剧','Ralph Fiennes|Tony Revolori'),244786:('剧情','Miles Teller|J. K. Simmons'),335984:('科幻','Ryan Gosling|Harrison Ford'),438631:('科幻','Timothée Chalamet|Rebecca Ferguson'),
95396:('科幻','Adam Scott|Britt Lower'),125988:('科幻','Rebecca Ferguson|Common'),100088:('剧情','Pedro Pascal|Bella Ramsey'),136315:('剧情','Jeremy Allen White|Ayo Edebiri'),95480:('惊悚','Gary Oldman|Jack Lowden'),70523:('科幻','Louis Hofmann|Lisa Vicari'),87917:('科幻','Joel Kinnaman|Michael Dorman'),1396:('犯罪','Bryan Cranston|Aaron Paul'),60059:('犯罪','Bob Odenkirk|Rhea Seehorn'),87108:('历史','Jared Harris|Stellan Skarsgård'),1429:('动画','Yuki Kaji|Yui Ishikawa'),209867:('动画','Atsumi Tanezaki|Kana Ichinose'),120089:('动画','Takuya Eguchi|Atsumi Tanezaki'),85937:('动画','Natsuki Hanae|Akari Kitō'),31911:('动画','Romi Park|Rie Kugimiya'),94609:('动画','黄莺|李元韬'),124364:('动画','苏尚卿|杨天翔'),106375:('动画','郭盛|郝祥海'),73263:('动画','山新|皇贞季'),79141:('动画','何小疯|姜广涛')}
for entry in MOVIES+SHOWS:
 title,original,year,tmdb,*library=entry
 folder=ROOT/(library[0] if library else '电影')/f'{original} ({year})'
 path=folder/'tvshow.nfo' if library else folder/f'movie-{tmdb}.nfo'
 tree=ET.parse(path);node=tree.getroot();genre,people=CREDITS[tmdb]
 if node.find('genre') is None:ET.SubElement(node,'genre').text=genre
 if not node.findall('actor'):
  for name in people.split('|'):
   actor=ET.SubElement(node,'actor');ET.SubElement(actor,'name').text=name
   ET.SubElement(actor,'type').text='Actor'
 tree.write(path,encoding='utf-8',xml_declaration=True)
print('Added real credit names and genres to 52 NFO records; existing richer credits preserved.')
