"""Check the files the server distributes against the pack sources and default hash."""
import hashlib
import json
import re
import struct
from pathlib import Path
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "resource-pack"
PACK = ROOT / "DragonUniverse-resource-pack-26.3.zip"


def check_reference(reference, folder, extension):
    if reference.startswith("dragonuniverse:"):
        name = reference.split(":", 1)[1]
        path = SOURCE / "assets" / "dragonuniverse" / folder / (name + extension)
        if not path.is_file():
            raise ValueError(f"{reference} references missing {path.relative_to(SOURCE)}")


def check_item(node):
    if node.get("type") == "minecraft:model":
        check_reference(node["model"], "models", ".json")
    elif node.get("type") == "minecraft:range_dispatch":
        check_item(node["fallback"])
        for entry in node["entries"]:
            check_item(entry["model"])
    else:
        raise ValueError(f"Unverified item model type: {node.get('type')}")


def main():
    config = (ROOT / "src/main/resources/config.yml").read_text()
    section = re.search(r"^resource-pack:\n((?: +[^\n]*\n)+)", config, re.M)
    expected = re.search(r"^ +sha1: ['\"]?([a-fA-F0-9]{40})\b", section[1], re.M)
    checksum = hashlib.sha1(PACK.read_bytes()).hexdigest()
    if not expected or checksum != expected[1].lower():
        raise ValueError(f"Bundled ZIP SHA-1 {checksum} differs from resource-pack.sha1")

    files = {path.relative_to(SOURCE).as_posix() for path in SOURCE.rglob("*") if path.is_file()}
    with ZipFile(PACK) as archive:
        members = [info.filename for info in archive.infolist() if not info.is_dir()]
        if sorted(members) != sorted(files):
            raise ValueError("ZIP file list differs from resource-pack/")
        for name in sorted(files):
            data = archive.read(name)
            if data != (SOURCE / name).read_bytes():
                raise ValueError(f"Stale packaged file: {name}")
            if name.endswith(".png"):
                if data[:8] != b"\x89PNG\r\n\x1a\n" or min(struct.unpack(">II", data[16:24])) == 0:
                    raise ValueError(f"Invalid PNG dimensions or signature: {name}")
            if not name.endswith((".json", ".mcmeta")):
                continue
            doc = json.loads(data)
            if "/items/" in name:
                check_item(doc["model"])
            elif "/models/" in name:
                check_reference(doc.get("parent", ""), "models", ".json")
                for ref in doc.get("textures", {}).values():
                    check_reference(ref, "textures", ".png")
            elif "/font/" in name:
                for provider in doc["providers"]:
                    check_reference(provider["file"], "textures", "")
            elif name.endswith("/sounds.json"):
                for event in doc.values():
                    for sound in event["sounds"]:
                        check_reference(sound, "sounds", ".ogg")
    print(f"Verified {len(files)} pack files, SHA-1 {checksum}")


if __name__ == "__main__":
    main()
