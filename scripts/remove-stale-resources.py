#!/usr/bin/env python3
"""Remove stale raster resources that were superseded by a same-named .webp.

Extracting a newer source archive over an older checkout does not delete files that were converted
or renamed, so e.g. `tile_flower.png` survives next to `tile_flower.webp` and AAPT fails with
"Duplicate resources". The .webp copy is the newer one (the PNG -> WebP conversion is lossless),
so the older raster file is deleted. Run before static checks and Gradle; also safe to run locally.

Permanent fix in git (clears the CI warnings): run once locally, then commit:

    python3 scripts/remove-stale-resources.py --git
    git commit -m "Remove stale PNG duplicates (replaced by WebP)"

With --git the files are removed through `git rm` (staged deletion); without it they are just
deleted from the working tree, which is what CI does.
"""
from __future__ import annotations

import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
APP_SRC = ROOT / "app" / "src"
SUPERSEDED = {".png", ".jpg", ".jpeg"}


def remove(path: Path, use_git: bool) -> None:
    if use_git and (ROOT / ".git").exists():
        result = subprocess.run(
            ["git", "rm", "-q", "--", str(path)], cwd=ROOT, capture_output=True, text=True
        )
        if result.returncode == 0:
            return
        # Untracked or git unavailable: fall back to a plain delete.
    path.unlink()


def main() -> int:
    use_git = "--git" in sys.argv[1:]
    removed = 0
    for res in sorted(APP_SRC.glob("*/res")):
        for folder in sorted(p for p in res.iterdir() if p.is_dir()):
            if folder.name.startswith("values"):
                continue
            files = [f for f in folder.iterdir() if f.is_file()]
            webp_stems = {f.name.split(".", 1)[0] for f in files if f.suffix.lower() == ".webp"}
            for f in sorted(files):
                if f.suffix.lower() in SUPERSEDED and f.name.split(".", 1)[0] in webp_stems:
                    rel = f.relative_to(ROOT)
                    remove(f, use_git)
                    removed += 1
                    if use_git:
                        print(f"Removed stale {rel} (superseded by .webp)")
                    else:
                        print(
                            f"::warning::Removed stale {rel} (superseded by .webp). "
                            "Run `python3 scripts/remove-stale-resources.py --git` once and commit."
                        )
    print(f"remove-stale-resources: {removed} file(s) removed")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
