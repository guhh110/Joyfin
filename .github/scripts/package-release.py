"""Package one universal APK, deriving version only from AGP metadata."""
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import sys

def main():
    variant = sys.argv[1]
    if variant not in {"debug", "release"}: raise SystemExit("Unsupported build variant")
    source = Path("app/build/outputs/apk") / variant
    metadata = source / "output-metadata.json"
    data = json.loads(metadata.read_text(encoding="utf-8"))
    elements = data["elements"]
    if data["applicationId"] != "com.guhh.joyfin" or len(elements) != 1 or elements[0]["filters"]:
        raise SystemExit("Expected one com.guhh.joyfin universal APK")
    element = elements[0]
    version = element["versionName"]
    if not re.fullmatch(r"[0-9]+\.[0-9]+\.[0-9]+", version) or element["versionCode"] <= 0:
        raise SystemExit("Expected stable semantic version and positive versionCode")
    tag = os.environ.get("JOYFIN_RELEASE_TAG")
    if tag and tag != "v" + version: raise SystemExit("Release tag does not match Gradle APK version")
    filename = element["outputFile"]
    if Path(filename).name != filename: raise SystemExit("Unexpected APK output path")
    output = Path("dist")
    output.mkdir(exist_ok=True)
    name = f"Joyfin-{version}{'-debug' if variant == 'debug' else ''}.apk"
    target = output / name
    shutil.copyfile(source / filename, target)
    shutil.copyfile(metadata, output / "output-metadata.json")
    digest = hashlib.sha256(target.read_bytes()).hexdigest()
    (output / "SHA256SUMS.txt").write_text(f"{digest}  {name}" + chr(10), encoding="utf-8")
    print(f"Packaged {name} and SHA256SUMS.txt")

if __name__ == "__main__": main()
