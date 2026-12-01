"""Package the editable 26.3 resource-pack assets without overwriting them."""
from pathlib import Path
import hashlib, zipfile
ROOT=Path(__file__).resolve().parents[1]
PACK=ROOT/'resource-pack'
OUT=ROOT/'DragonUniverse-resource-pack-26.3.zip'
with zipfile.ZipFile(OUT,'w',zipfile.ZIP_DEFLATED) as z:
    for p in sorted(PACK.rglob('*')):
        if p.is_file(): z.write(p,p.relative_to(PACK).as_posix())
print(OUT,hashlib.sha1(OUT.read_bytes()).hexdigest())
