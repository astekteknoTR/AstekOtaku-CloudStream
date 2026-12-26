#!/usr/bin/env python3
"""Derlenmiş ArsivTR.cs3 dosyasını plugins/ altına koyar ve kataloğun sonuna tek kayıt ekler.

Kullanım: python3 tools/add_arsivtr.py ArsivTR.cs3
Var olan kayıtların baytlarına, repo.json'a ve logoya dokunmaz.
"""
import hashlib, json, shutil, sys, zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
CATALOG = ROOT / "catalogs/merged-v12.json"
RAW = "https://raw.githubusercontent.com/astekteknoTR/AstekOtaku-CloudStream/main"
NAME = "ArsivTR"

cs3 = Path(sys.argv[1])
with zipfile.ZipFile(cs3) as z:
    manifest = json.loads(z.read("manifest.json"))
    if "classes.dex" not in z.namelist():
        sys.exit("classes.dex yok: bu bir CloudStream eklentisi değil.")
if manifest["pluginClassName"] != "com.astekotaku.arsivtr.ArsivTRPlugin":
    sys.exit("Beklenmeyen eklenti sınıfı: " + manifest["pluginClassName"])

raw = CATALOG.read_bytes()
before = json.loads(raw.decode("utf-8-sig"))
if any(p["internalName"] == NAME for p in before):
    sys.exit(f"{NAME} katalogda zaten var; güncelleme için eski kaydı elle değiştir.")

digest = hashlib.sha256(cs3.read_bytes()).hexdigest()
entry = {
    "url": f"{RAW}/plugins/{NAME}.cs3?v={digest[:12]}",
    "status": 3,
    "version": manifest["version"],
    "name": NAME,
    "internalName": NAME,
    "authors": ["AstekOtaku"],
    "description": "Internet Archive'daki açık lisanslı Türkçe ders videoları ve belgeseller. Yalnızca yayıncısı doğrulanan içerikler oynatılır.",
    "fileSize": cs3.stat().st_size,
    "repositoryUrl": "https://github.com/astekteknoTR/AstekOtaku-CloudStream",
    "language": "tr",
    "tvTypes": ["TvSeries", "Documentary"],
    "iconUrl": f"{RAW}/assets/astekotaku-logo.webp",
    "apiVersion": 1,
    "fileHash": f"sha256-{digest}",
}
body = raw.rstrip()
assert body.endswith(b"]")
head = body[:-1].rstrip()
text = "\n".join("  " + line for line in json.dumps(entry, ensure_ascii=False, indent=2).splitlines())
new = head + b",\n" + text.encode() + b"\n]" + raw[len(body):]

after = json.loads(new.decode("utf-8-sig"))
assert after[:-1] == before and after[-1] == entry and new.startswith(head)
(ROOT / "plugins").mkdir(exist_ok=True)
shutil.copyfile(cs3, ROOT / f"plugins/{NAME}.cs3")
CATALOG.write_bytes(new)
print(f"{len(before)} kayıt aynen korundu, toplam {len(after)}. sha256={digest}")
