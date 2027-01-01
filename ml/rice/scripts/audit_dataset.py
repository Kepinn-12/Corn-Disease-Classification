"""Conservative inventory: no automatic label equivalence or split changes."""
import csv
import hashlib
import json
from collections import Counter
from pathlib import Path
from PIL import Image, ImageOps, UnidentifiedImageError

ROOT = Path(__file__).resolve().parents[1]
RAW = ROOT / 'datasets' / 'raw'
REPORT = ROOT / 'reports'
EXT = {'.jpg', '.jpeg', '.png', '.bmp', '.webp', '.tif', '.tiff'}

def main():
    REPORT.mkdir(parents=True, exist_ok=True)
    rows, counts, hashes = [], Counter(), {}
    for path in sorted(RAW.rglob('*')):
        if not path.is_file() or path.suffix.lower() not in EXT:
            continue
        rel = path.relative_to(RAW)
        row = dict(path=str(rel), source=rel.parts[0], original_label=path.parent.name,
                   original_split=next((p for p in rel.parts if p.lower() in ('train', 'valid', 'validation', 'test')), ''),
                   width='', height='', mode='', sha256='', duplicate_group='', normalized_label='', final_split='', status='ok', reason='')
        try:
            h = hashlib.sha256()
            with path.open('rb') as f:
                for block in iter(lambda: f.read(1048576), b''):
                    h.update(block)
            row['sha256'] = h.hexdigest()
            with Image.open(path) as im:
                im.verify()
            with Image.open(path) as im:
                im = ImageOps.exif_transpose(im)
                row.update(width=im.width, height=im.height, mode=im.mode)
            row['duplicate_group'] = row['sha256']
            hashes.setdefault(row['sha256'], []).append(str(rel))
            counts[f"{row['source']}/{row['original_label']}"] += 1
        except (OSError, ValueError, UnidentifiedImageError) as e:
            row.update(status='excluded', reason=type(e).__name__)
        rows.append(row)
    fields = ['path','source','original_label','normalized_label','original_split','final_split','width','height','mode','sha256','duplicate_group','status','reason']
    with (REPORT / 'dataset_audit.csv').open('w', newline='', encoding='utf-8') as f:
        w = csv.DictWriter(f, fieldnames=fields); w.writeheader(); w.writerows(rows)
    duplicates = {k:v for k,v in hashes.items() if len(v)>1}
    (REPORT / 'dataset_statistics.json').write_text(json.dumps({'images':len(rows),'valid_by_source_label':dict(counts),'invalid':sum(r['status'] != 'ok' for r in rows),'exact_duplicate_groups':len(duplicates)}, indent=2), encoding='utf-8')
    (REPORT / 'exact_duplicates.json').write_text(json.dumps(duplicates, indent=2), encoding='utf-8')
    groups = {}
    for row in rows:
        if row['sha256']:
            groups.setdefault(row['sha256'], []).append(row)
    with (REPORT / 'duplicate_report.csv').open('w', newline='', encoding='utf-8') as f:
        w = csv.DictWriter(f, fieldnames=['sha256', 'path', 'source', 'original_label', 'original_split', 'cross_split', 'label_conflict'])
        w.writeheader()
        for checksum, group in groups.items():
            if len(group) < 2:
                continue
            splits = {r['original_split'].lower().replace('validation', 'valid') for r in group if r['original_split']}
            labels = {r['original_label'].casefold() for r in group}
            for row in group:
                w.writerow({**{k: row[k] for k in ('path', 'source', 'original_label', 'original_split')},
                            'sha256': checksum, 'cross_split': len(splits) > 1,
                            'label_conflict': len(labels) > 1})
    with (REPORT / 'excluded_images.csv').open('w', newline='', encoding='utf-8') as f:
        w = csv.DictWriter(f, fieldnames=fields); w.writeheader()
        w.writerows(r for r in rows if r['status'] != 'ok')
    (REPORT / 'dataset_audit_report.md').write_text(
        '# Inventaris dataset padi\n\n'
        f'Gambar ditemukan: {len(rows)}. Gambar tidak valid: {sum(r["status"] != "ok" for r in rows)}. '
        f'Kelompok duplikat identik: {len(duplicates)}.\n\n'
        'Duplikat lintas split dan perbedaan nama label perlu diperiksa pada duplicate_report.csv. '
        'Nama label yang berbeda tidak selalu berarti anotasi salah. '
        'Kolom label baku dan split akhir sengaja kosong hingga diverifikasi. '
        'Audit ini belum mendeteksi duplikat mirip, augmentasi, CSV label, kualitas citra, '
        'atau kebocoran yang tidak identik; jangan gunakan sebagai bukti dataset bebas kebocoran.\n', encoding='utf-8')
    print('Inventaris:', len(rows), 'gambar; hasil:', REPORT)
    if not rows:
        raise SystemExit('Tidak ada gambar; impor dataset terlebih dahulu.')

if __name__ == '__main__':
    main()
