"""Verificações locais e de CI sem ler chaves de assinatura ou dados do aparelho."""
import argparse
import json
import re
import sys
from pathlib import Path
from xml.etree import ElementTree as ET
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]


def release_title(tag):
    match = re.fullmatch(r"v[0-9]+\.[0-9]+\.[0-9]+(?:-([A-Z]+)-[0-9]+)?", tag)
    if not match:
        sys.exit("Tag inválida")
    if not match[1]:
        return f"KrillionApps {tag}"
    app = match[1].lower()
    if app not in (ROOT / "tools/active-apps.txt").read_text().splitlines():
        sys.exit("App fora da distribuição")
    names = ET.parse(ROOT / "apps/manager/src/main/res/values/strings.xml")
    display = names.findtext(f"string[@name='app_{app}_name']")
    if not display or not re.fullmatch(r"[A-Za-z0-9 ]+", display):
        sys.exit("Nome de app inválido")
    return f"Krillion {display.removeprefix('Krillion ')} {tag[1:]}"


def verify(check_apks):
    errors = []
    active = (ROOT / "tools/active-apps.txt").read_text().splitlines()
    catalog = (ROOT / "apps/manager/src/main/java/com/krillion/manager/model/KrillionAppCatalog.kt").read_text(encoding="utf8")
    ids = re.findall(r'^\s*id = "([a-z]+)"', catalog, re.M)
    if sorted(ids) != sorted(active) or len(set(active)) != len(active) or "video" in active:
        errors.append("Catálogo do Manager divergente da lista de distribuição")
    for name in active:
        base = ROOT / "apps" / name
        config = (base / "build.gradle.kts").read_text(encoding="utf8")
        if f'applicationId = "com.krillion.{name}"' not in config:
            errors.append(f"{name} tem identificador inesperado")
        keys = []
        for folder in ("values", "values-pt-rBR"):
            resources = ET.parse(base / "src/main/res" / folder / "strings.xml")
            keys.append({node.attrib["name"] for node in resources.findall("string")})
        if keys[0] != keys[1]:
            errors.append(f"{name} sem paridade de strings {sorted(keys[0] ^ keys[1])}")
        if check_apks:
            outputs = base / "build/outputs/apk"
            meta = json.loads((outputs / "debug/output-metadata.json").read_text())
            if meta["applicationId"] != f"com.krillion.{name}":
                errors.append(f"{name} com pacote incorreto")
            if not (outputs / "debug" / f"{name}-debug.apk").is_file():
                errors.append(f"{name} sem APK")
            with ZipFile(outputs / "androidTest/debug" / f"{name}-debug-androidTest.apk") as apk:
                if not any(b"Lcom/krillion/quality/SuiteSmoke;" in apk.read(p)
                           for p in apk.namelist() if p.endswith(".dex")):
                    errors.append(f"{name} sem teste no DEX")
    if errors:
        sys.exit("\n".join(errors))
    print(f"{len(active)} apps verificados. APKs incluídos na verificação: {check_apks}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--apks", action="store_true")
    parser.add_argument("--release-title")
    args = parser.parse_args()
    if args.release_title is not None:
        print(release_title(args.release_title))
    else:
        verify(args.apks)
