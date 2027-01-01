"""Fetch or import a ZIP without overwriting raw data. Never print signed URLs."""
import argparse
import datetime
import hashlib
import json
import os
from pathlib import Path
import shutil
import tempfile
import urllib.request
import zipfile

ROOT = Path(__file__).resolve().parents[1]

def digest(path):
    h = hashlib.sha256()
    with path.open('rb') as f:
        for block in iter(lambda: f.read(1024 * 1024), b''):
            h.update(block)
    return h.hexdigest()

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('source', choices=['roboflow', 'mendeley'])
    parser.add_argument('--zip', type=Path, help='Arsip ZIP lokal resmi')
    args = parser.parse_args()
    raw = ROOT / 'datasets' / 'raw'
    raw.mkdir(parents=True, exist_ok=True)
    dest = raw / args.source
    if dest.exists():
        raise SystemExit('Tujuan sudah ada; tidak akan ditimpa: ' + str(dest))
    with tempfile.TemporaryDirectory(dir=raw) as tmp:
        temp = Path(tmp)
        archive = temp / 'dataset.zip'
        if args.zip:
            shutil.copyfile(args.zip, archive)
        elif args.source == 'roboflow':
            url = os.environ.get('ROBOFLOW_RICE_DOWNLOAD_URL')
            if not url:
                raise SystemExit('ROBOFLOW_RICE_DOWNLOAD_URL tidak tersedia; gunakan --zip.')
            try:
                with urllib.request.urlopen(url, timeout=120) as response, archive.open('wb') as out:
                    shutil.copyfileobj(response, out)
            except Exception:
                raise SystemExit('Unduhan gagal; coba kembali atau gunakan --zip lokal.') from None
        else:
            raise SystemExit('Unduh ZIP resmi Mendeley melalui browser, lalu gunakan --zip.')
        try:
            with zipfile.ZipFile(archive) as z:
                if z.testzip() is not None:
                    raise ValueError('CRC ZIP tidak cocok')
                extract = temp / 'extracted'
                extract.mkdir()
                for info in z.infolist():
                    target = (extract / info.filename).resolve()
                    if not target.is_relative_to(extract.resolve()) or (info.external_attr >> 16) & 0o170000 == 0o120000:
                        raise ValueError('Entri ZIP tidak aman')
                z.extractall(extract)
        except (zipfile.BadZipFile, ValueError) as e:
            raise SystemExit('Arsip tidak valid atau tidak aman: ' + str(e)) from None
        provenance = {'source': args.source, 'version': 1, 'imported_utc': datetime.datetime.now(datetime.timezone.utc).isoformat(), 'archive_sha256': digest(archive), 'license_expected': 'CC BY 4.0; verifikasi pada sumber'}
        (extract / '_provenance.json').write_text(json.dumps(provenance, indent=2), encoding='utf-8')
        extract.rename(dest)
    print('Dataset diimpor:', dest)

if __name__ == '__main__':
    main()
