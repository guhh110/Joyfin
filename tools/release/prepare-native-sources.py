"""Archive pinned upstream source without credentials or local paths."""
import argparse
import hashlib
import io
import json
from pathlib import Path, PurePosixPath
import tarfile
import urllib.request


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--output', type=Path, default=Path('build/release-materials'))
    parser.add_argument('--proxy', help='Optional HTTP(S) proxy for this command only')
    args = parser.parse_args()
    args.output.mkdir(parents=True, exist_ok=True)
    manifest = json.loads(Path('tools/release/native-sources.json').read_text(encoding='utf-8'))
    handler = urllib.request.ProxyHandler({'http': args.proxy, 'https': args.proxy}) if args.proxy else urllib.request.ProxyHandler()
    opener = urllib.request.build_opener(handler)
    downloads = []
    bundle = args.output / 'Joyfin-libass-0.5.1-sources.tar.gz'
    with tarfile.open(bundle, 'w:gz', format=tarfile.PAX_FORMAT) as target:
        def add_bytes(name, data):
            info = tarfile.TarInfo(name)
            info.size = len(data)
            info.mode = 0o644
            target.addfile(info, io.BytesIO(data))

        for component in manifest['components']:
            repository = component['repository'].removeprefix('https://github.com/')
            revision = component['revision']
            if len(revision) != 40 or any(c not in '0123456789abcdef' for c in revision):
                raise SystemExit('Expected a pinned 40-character source revision')
            url = f'https://codeload.github.com/{repository}/tar.gz/{revision}'
            request = urllib.request.Request(url, headers={'User-Agent': 'Joyfin-source-bundle'})
            with opener.open(request, timeout=120) as response:
                data = response.read()
            downloads.append({'name': component['name'], 'url': url, 'sha256': hashlib.sha256(data).hexdigest()})
            with tarfile.open(fileobj=io.BytesIO(data), mode='r:gz') as source:
                for member in source:
                    path = PurePosixPath(member.name)
                    if path.is_absolute() or '..' in path.parts:
                        raise SystemExit('Unsafe upstream archive path')
                    relative = PurePosixPath(*path.parts[1:])
                    if not relative.parts:
                        continue
                    member.name = str(PurePosixPath(component['destination']) / relative)
                    member.uid = member.gid = 0
                    member.uname = member.gname = ''
                    member.pax_headers = {}
                    if member.issym() or member.islnk():
                        link = PurePosixPath(member.linkname)
                        if link.is_absolute() or '..' in link.parts:
                            raise SystemExit('Upstream archive contains an unsafe link')
                    if member.isfile():
                        target.addfile(member, source.extractfile(member))
                    elif member.isdir() or member.issym():
                        target.addfile(member)
            print(f"Archived {component['name']} at pinned revision", flush=True)

        add_bytes('SOURCE-MANIFEST.json', json.dumps(manifest, indent=2).encode())
        add_bytes('DOWNLOAD-CHECKSUMS.json', json.dumps(downloads, indent=2).encode())
        add_bytes('BUILD-NOTICE.txt', Path('app/src/main/assets/licenses/ASS-NOTICE.txt').read_bytes())
        for path in Path('app/src/main/assets/licenses').iterdir():
            if path.is_file():
                add_bytes('licenses/' + path.name, path.read_bytes())
    checksum = hashlib.sha256(bundle.read_bytes()).hexdigest()
    (args.output / 'SOURCE-SHA256SUMS.txt').write_text(f'{checksum}  {bundle.name}' + chr(10), encoding='utf-8')
    print('Created pinned source archive and checksum; no signing material included')


if __name__ == '__main__':
    main()
