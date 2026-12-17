"""Stream the verified logical partitions from a published super.img archive."""
from pathlib import Path
from zipfile import ZipFile
import argparse,hashlib,json
layout=json.loads(Path(__file__).with_name('partitions.json').read_text())
cli=argparse.ArgumentParser(description=__doc__)
cli.add_argument('archive', type=Path)
cli.add_argument('edition', choices=['stock','enhanced'])
cli.add_argument('destination', type=Path)
cli.add_argument('--only',choices=sorted(layout))
args=cli.parse_args()
checks=Path(__file__).with_name('SHA256SUMS.txt').read_text().splitlines()
name=f'Newal-{args.edition}-PARTITIONS-NOT-OTA.zip'
expected={row.split()[1]:row.split()[0] for row in checks}[name]
with args.archive.open('rb') as file:
    if hashlib.file_digest(file,'sha256').hexdigest()!=expected:
        raise SystemExit('Archive checksum mismatch')
    args.destination.mkdir(parents=True,exist_ok=False)
    with ZipFile(file) as archive, archive.open('super.img') as stream:
        for key,record in sorted(layout.items(),key=lambda pair:pair[1]['offset']):
            if args.only and key!=args.only:
                continue
            stream.seek(record['offset'])
            remaining=record['bytes']
            tmp=args.destination/(key+'.partial')
            digest=hashlib.sha256()
            with tmp.open('xb') as out:
                while remaining:
                    data=stream.read(min(1<<22,remaining))
                    if not data:
                        raise SystemExit('Unexpected EOF')
                    out.write(data)
                    digest.update(data)
                    remaining-=len(data)
            if digest.hexdigest()!=record[args.edition]:
                raise SystemExit('Logical partition mismatch: '+key)
            tmp.rename(tmp.with_suffix('.img'))
            print(key,'OK')
