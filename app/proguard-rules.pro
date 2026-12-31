# ass-media 0.5.1 reads these Media3 fields by reflection.
-keepclassmembers class androidx.media3.extractor.mkv.MatroskaExtractor {
    *** extractorOutput;
    *** subtitleSample;
}
# Native JNI resolves these wrapper types and members by their original names.
-keep class io.github.peerless2012.ass.** { *; }
