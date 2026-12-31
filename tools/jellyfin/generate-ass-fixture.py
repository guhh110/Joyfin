"""Generate a silent synthetic clip and original ASS text; no film/audio downloads."""
import argparse
import pathlib
import subprocess

ASS = r"""[Script Info]
ScriptType: v4.00+
PlayResX: 1280
PlayResY: 720
WrapStyle: 0
ScaledBorderAndShadow: yes
[V4+ Styles]
Format: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, OutlineColour, BackColour, Bold, Italic, Underline, StrikeOut, ScaleX, ScaleY, Spacing, Angle, BorderStyle, Outline, Shadow, Alignment, MarginL, MarginR, MarginV, Encoding
Style: Default,Roboto,40,&H0000FFFF,&H000000FF,&H00000000,&H80000000,0,0,0,0,100,100,0,0,1,2,1,2,30,30,36,1
[Events]
Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text
Dialogue: 0,0:00:00.00,0:00:29.00,Default,,0,0,0,,{\an7\pos(60,50)\c&H00FF00&}JOYFIN ASS / 字幕测试 日本語
Dialogue: 0,0:00:00.00,0:00:29.00,Default,,0,0,0,,{\an2\pos(640,650)}Synthetic subtitle / 合成测试
Dialogue: 1,0:00:00.00,0:00:20.00,Default,,0,0,0,,{\an7\move(60,250,900,250,0,20000)\c&HFF8800&\fad(300,300)}MOVING ASS
Dialogue: 2,0:00:00.00,0:00:20.00,Default,,0,0,0,,{\an7\pos(60,400)\t(0,15000,\fscx150\fscy150)}{\kf400}KARA{\kf400}OKE {\kf400}TEST
"""

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--ffmpeg', required=True)
    parser.add_argument('--font', required=True, help='Local Roboto TTF to attach; not copied separately')
    parser.add_argument('--output', required=True)
    args = parser.parse_args()
    dest = pathlib.Path(args.output)
    dest.mkdir(parents=True, exist_ok=True)
    # Raw literals above keep ASS escape tags readable in this generator.
    (dest / 'styled.ass').write_text(ASS.replace(chr(92) * 2, chr(92)), encoding='utf-8')
    (dest / 'plain.srt').write_text('1\n00:00:00,000 --> 00:00:29,000\nSynthetic test subtitle\n', encoding='utf-8')
    subprocess.run([args.ffmpeg, '-hide_banner', '-loglevel', 'error', '-y',
        '-f', 'lavfi', '-i', 'color=c=0x101018:s=1280x720:r=24:d=30',
        '-i', str(dest / 'styled.ass'), '-i', str(dest / 'plain.srt'),
        '-map', '0:v', '-map', '1:s', '-map', '2:s', '-c:v', 'libx264',
        '-preset', 'ultrafast', '-crf', '35', '-c:s', 'copy',
        '-metadata:s:s:0', 'title=Embedded ASS', '-metadata:s:s:1', 'title=Plain SRT',
        '-attach', args.font, '-metadata:s:t', 'mimetype=application/x-truetype-font',
        str(dest / 'styled.mkv')], check=True)

if __name__ == '__main__':
    main()
