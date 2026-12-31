# Synthetic ASS fixture

styled.mkv is a 30-second silent color clip with original test subtitles, an
embedded ASS track, an SRT track and a Roboto font attachment. It contains no
film footage or music. styled.ass is the equivalent external subtitle.

Regenerate using tools/jellyfin/generate-ass-fixture.py with the local FFmpeg
executable and /system/fonts/Roboto-Regular.ttf pulled from the TV emulator:

python tools/jellyfin/generate-ass-fixture.py --ffmpeg <ffmpeg> --font <Roboto-Regular.ttf> --output app/src/androidTest/assets

Roboto: Copyright 2011 Google Inc. All Rights Reserved. Apache License 2.0;
see Roboto-LICENSE.txt. No test assets are included in the production APK.
