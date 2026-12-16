#!/usr/bin/env python3
"""Remove obsolete MaYlove Voice artifacts from legacy working trees before Android builds."""
from pathlib import Path
import re
import shutil
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
APP = ROOT / "app"
SRC = APP / "src"

# Old Voice implementation and tests must not survive when a new source archive
# is extracted over an older checkout. Remove the package from every source set.
if SRC.exists():
    for package_dir in sorted(
        (path for path in SRC.rglob("*") if path.is_dir() and path.name.casefold() == "voice"),
        key=lambda path: len(path.parts),
        reverse=True,
    ):
        shutil.rmtree(package_dir, ignore_errors=False)


# Remove legacy Voice implementation files even if they were moved outside a
# package directory named "voice" in an older repository commit.
if SRC.exists():
    for source_file in list(SRC.rglob("*.kt")) + list(SRC.rglob("*.java")):
        try:
            content = source_file.read_text(encoding="utf-8")
        except UnicodeDecodeError:
            continue
        if re.search(r"MayloveVoiceService|k2fsa|sherpa[-.]onnx", content, re.IGNORECASE):
            source_file.unlink()

# Remove obsolete Voice accessibility metadata regardless of resource qualifier.
if SRC.exists():
    for resource_file in SRC.rglob("*.xml"):
        if "voice" in resource_file.name.casefold() and ("accessibility" in resource_file.name.casefold() or "service" in resource_file.name.casefold()):
            resource_file.unlink(missing_ok=True)

# Remove orphaned accessibility description strings from all Android resource files.
if SRC.exists():
    for resource_file in SRC.rglob("*.xml"):
        try:
            resource_tree = ET.parse(resource_file)
            resource_root = resource_tree.getroot()
            changed = False
            for parent in resource_root.iter():
                for child in list(parent):
                    if child.tag == "string" and child.attrib.get("name", "").casefold().startswith("maylove_voice_"):
                        parent.remove(child)
                        changed = True
            if changed:
                ET.indent(resource_tree, space="    ")
                resource_tree.write(resource_file, encoding="utf-8", xml_declaration=True)
        except ET.ParseError:
            raise SystemExit(f"Invalid Android resource XML: {resource_file}")

# Remove stale Voice accessibility service declarations from every source manifest.
if SRC.exists():
    for manifest in SRC.rglob("AndroidManifest.xml"):
        tree = ET.parse(manifest)
        root = tree.getroot()
        android_name = "{http://schemas.android.com/apk/res/android}name"
        changed = False
        for parent in root.iter():
            for child in list(parent):
                if child.tag == "service" and (
                    "MayloveVoiceService" in child.attrib.get(android_name, "")
                    or "maylove.voice" in child.attrib.get(android_name, "").casefold()
                ):
                    parent.remove(child)
                    changed = True
        if changed:
            ET.indent(tree, space="    ")
            tree.write(manifest, encoding="utf-8", xml_declaration=True)

# Remove obsolete sherpa-onnx / k2fsa dependency declarations if present.
for gradle_file in (
    APP / "build.gradle.kts",
    ROOT / "build.gradle.kts",
    ROOT / "gradle/libs.versions.toml",
):
    if gradle_file.exists():
        original = gradle_file.read_text(encoding="utf-8")
        cleaned = "\n".join(
            line for line in original.splitlines()
            if not re.search(r"(k2fsa|sherpa[-.]onnx)", line, re.IGNORECASE)
        ) + "\n"
        if cleaned != original:
            gradle_file.write_text(cleaned, encoding="utf-8")

# Fail early if legacy Voice symbols/dependencies remain in any source set.
patterns = re.compile(
    r"(k2fsa|sherpa[-.]onnx|MayloveVoiceService|maylove_voice_|"
    r"VoiceCommandParser|\bVoiceCommand\b)",
    re.IGNORECASE,
)
scan_roots = [SRC, APP / "build.gradle.kts", ROOT / "build.gradle.kts", ROOT / "gradle/libs.versions.toml"]
remaining = []
for scan_root in scan_roots:
    files = [scan_root] if scan_root.is_file() else (
        scan_root.rglob("*") if scan_root.exists() else []
    )
    for file in files:
        if file.is_file() and file.suffix.lower() in {".kt", ".java", ".xml", ".kts", ".toml"}:
            try:
                for line_no, line in enumerate(file.read_text(encoding="utf-8").splitlines(), 1):
                    if patterns.search(line):
                        remaining.append(f"{file.relative_to(ROOT)}:{line_no}: {line.strip()}")
            except UnicodeDecodeError:
                pass
if remaining:
    raise SystemExit("Obsolete Voice references remain:\n" + "\n".join(remaining))
print("Legacy MaYlove Voice source, tests, resources, and dependencies removed/verified absent.")
