#!/usr/bin/env python3
"""Static error detection for MaYlove Launcher before Gradle runs.

Catches structural issues that produce opaque CI failures later, for example:
  - @Test methods outside a class body → JUnit InvalidTestClassError
  - Forbidden hidden Android API constants that break compileSdk 34+
  - Obvious brace imbalance in Kotlin sources under app/src
  - Duplicate package+class declarations
  - Test file / class name mismatches
  - Orphaned @Composable annotations (a declaration inserted between the annotation and its function
    makes Kotlin attach it to the wrong target: "WRONG_ANNOTATION_TARGET")
  - Duplicate Android resources (same name, different extension in one res folder, e.g. a stale
    foo.png left next to foo.webp after a format conversion) → AAPT "Duplicate resources"

Exit codes:
  0 — no issues
  1 — one or more errors (CI should fail)
"""
from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
APP_SRC = ROOT / "app" / "src"
MAIN_SRC = APP_SRC / "main"
TEST_SRC = APP_SRC / "test"

errors: list[str] = []
warnings: list[str] = []


def rel(path: Path) -> str:
    try:
        return str(path.relative_to(ROOT))
    except ValueError:
        return str(path)


def read_text(path: Path) -> str | None:
    try:
        return path.read_text(encoding="utf-8")
    except (OSError, UnicodeDecodeError) as exc:
        errors.append(f"{rel(path)}: cannot read file ({exc})")
        return None


def strip_kotlin_comments(text: str) -> str:
    """Replace comments with spaces (preserve newlines) so searches ignore docs."""
    out: list[str] = []
    i = 0
    n = len(text)
    in_string = False
    string_ch = ""
    in_line = False
    in_block = False
    while i < n:
        ch = text[i]
        nxt = text[i + 1] if i + 1 < n else ""
        if in_line:
            if ch == "\n":
                in_line = False
                out.append(ch)
            else:
                out.append(" ")
            i += 1
            continue
        if in_block:
            if ch == "*" and nxt == "/":
                in_block = False
                out.append("  ")
                i += 2
                continue
            out.append("\n" if ch == "\n" else " ")
            i += 1
            continue
        if in_string:
            out.append(ch)
            if ch == "\\":
                if i + 1 < n:
                    out.append(text[i + 1])
                i += 2
                continue
            if ch == string_ch:
                in_string = False
            i += 1
            continue
        if ch == "/" and nxt == "/":
            in_line = True
            out.append("  ")
            i += 2
            continue
        if ch == "/" and nxt == "*":
            in_block = True
            out.append("  ")
            i += 2
            continue
        if ch in ('"', "'", "`"):
            in_string = True
            string_ch = ch
            out.append(ch)
            i += 1
            continue
        out.append(ch)
        i += 1
    return "".join(out)


def brace_balance(text: str) -> int:
    """Net { minus } ignoring strings and comments."""
    code = strip_kotlin_comments(text)
    depth = 0
    in_string = False
    string_ch = ""
    i = 0
    n = len(code)
    while i < n:
        ch = code[i]
        if in_string:
            if ch == "\\":
                i += 2
                continue
            if ch == string_ch:
                in_string = False
            i += 1
            continue
        if ch in ('"', "'", "`"):
            in_string = True
            string_ch = ch
            i += 1
            continue
        if ch == "{":
            depth += 1
        elif ch == "}":
            depth -= 1
        i += 1
    return depth


def check_brace_balance(path: Path, text: str) -> None:
    depth = brace_balance(text)
    if depth != 0:
        errors.append(
            f"{rel(path)}: unbalanced braces (net depth {depth:+d}). "
            "Likely missing or extra '}}' — can place methods outside a class."
        )


CLASS_DECL = re.compile(
    r"^\s*(?:(?:public|internal|private|protected|open|data|sealed|enum|abstract|inner)\s+)*"
    r"class\s+([A-Za-z_][A-Za-z0-9_]*)",
    re.MULTILINE,
)


def check_test_structure(path: Path, text: str) -> None:
    """Ensure every @Test sits inside at least one class body."""
    if "@Test" not in text:
        return

    code = text
    depth = 0
    class_depth_stack: list[int] = []
    in_string = False
    string_ch = ""
    in_line_comment = False
    in_block_comment = False
    line_no = 1
    i = 0
    n = len(code)
    orphan_tests: list[int] = []

    def at_line_start(idx: int) -> bool:
        j = idx - 1
        while j >= 0 and code[j] in " \t":
            j -= 1
        return j < 0 or code[j] == "\n"

    while i < n:
        ch = code[i]
        nxt = code[i + 1] if i + 1 < n else ""
        if ch == "\n":
            line_no += 1
            in_line_comment = False
            i += 1
            continue
        if in_line_comment:
            i += 1
            continue
        if in_block_comment:
            if ch == "*" and nxt == "/":
                in_block_comment = False
                i += 2
                continue
            i += 1
            continue
        if in_string:
            if ch == "\\":
                i += 2
                continue
            if ch == string_ch:
                in_string = False
            i += 1
            continue
        if ch == "/" and nxt == "/":
            in_line_comment = True
            i += 2
            continue
        if ch == "/" and nxt == "*":
            in_block_comment = True
            i += 2
            continue
        if ch in ('"', "'", "`"):
            in_string = True
            string_ch = ch
            i += 1
            continue

        if ch == "{":
            depth += 1
            line_start = code.rfind("\n", 0, i) + 1
            line_prefix = code[line_start:i]
            if re.search(r"\bclass\b", line_prefix):
                class_depth_stack.append(depth)
            i += 1
            continue
        if ch == "}":
            if class_depth_stack and class_depth_stack[-1] == depth:
                class_depth_stack.pop()
            depth -= 1
            i += 1
            continue

        if ch == "@" and at_line_start(i) and code.startswith("@Test", i):
            if not class_depth_stack:
                orphan_tests.append(line_no)
            i += 5
            continue

        i += 1

    for ln in orphan_tests:
        errors.append(
            f"{rel(path)}:{ln}: @Test appears outside any class body "
            "(causes JUnit InvalidTestClassError)."
        )

    classes = CLASS_DECL.findall(text)
    if path.name.endswith("Test.kt") and classes:
        expected = path.stem
        if expected not in classes:
            warnings.append(
                f"{rel(path)}: file name '{path.name}' does not match any class "
                f"among {classes}."
            )


FORBIDDEN_API = [
    (
        re.compile(r"Settings\.Secure\.ENABLED_NOTIFICATION_LISTENERS"),
        "Settings.Secure.ENABLED_NOTIFICATION_LISTENERS is @hide and missing from "
        "public SDK (compileSdk 34+). Use the string key "
        '"enabled_notification_listeners" instead.',
    ),
]


def check_forbidden_api(path: Path, text: str) -> None:
    norm = rel(path).replace("\\", "/")
    if "/main/" not in norm:
        return
    code = strip_kotlin_comments(text)
    for pattern, message in FORBIDDEN_API:
        for match in pattern.finditer(code):
            line = code.count("\n", 0, match.start()) + 1
            errors.append(f"{rel(path)}:{line}: {message}")


def check_duplicate_package_class(paths: list[Path]) -> None:
    seen: dict[tuple[str, str], Path] = {}
    pkg_re = re.compile(r"^package\s+([\w.]+)", re.MULTILINE)
    for path in paths:
        text = read_text(path)
        if text is None:
            continue
        pkg_m = pkg_re.search(text)
        if not pkg_m:
            continue
        pkg = pkg_m.group(1)
        for cls in CLASS_DECL.findall(text):
            key = (pkg, cls)
            if key in seen:
                errors.append(
                    f"{rel(path)}: duplicate class {pkg}.{cls} "
                    f"(also declared in {rel(seen[key])})."
                )
            else:
                seen[key] = path


def iter_kt_files(root: Path) -> list[Path]:
    if not root.exists():
        return []
    return sorted(root.rglob("*.kt"))


def check_orphan_composable(path: Path, text: str) -> None:
    """Flag a lone `@Composable` line whose next declaration is not a function.

    Typical cause: something (a const, a helper) is pasted between the annotation and its function,
    so Kotlin applies @Composable to the wrong target and the build fails deep inside the compiler.
    Comments are stripped first, so a KDoc block between the two lines does not hide the problem.
    """
    lines = strip_kotlin_comments(text).splitlines()
    for i, line in enumerate(lines):
        if line.strip() != "@Composable":
            continue
        j = i + 1
        depth = 0  # parentheses still open in a multi-line annotation such as @Suppress(...)
        while j < len(lines):
            stripped = lines[j].strip()
            if depth > 0:
                depth += stripped.count("(") - stripped.count(")")
            elif not stripped:
                pass
            elif stripped.startswith("@"):
                depth = max(0, stripped.count("(") - stripped.count(")"))
            else:
                break
            j += 1
        target = lines[j].strip() if j < len(lines) else ""
        if not re.search(r"\bfun\b", target):
            errors.append(
                f"{rel(path)}:{i + 1}: @Composable is not followed by a function "
                f"declaration (next declaration: '{target[:70]}')"
            )


def check_duplicate_resources() -> None:
    """Fail on res files that define the same resource twice (e.g. foo.png and foo.webp).

    Copying a new version of the project over an old checkout does not delete files that were
    removed or renamed, so a converted image leaves its old copy behind and AAPT fails with
    "Duplicate resources" deep inside Gradle.
    """
    for res in sorted(APP_SRC.glob("*/res")):
        for folder in sorted(p for p in res.iterdir() if p.is_dir()):
            if folder.name.startswith("values"):
                continue  # file names inside values*/ are arbitrary; resources are declared in XML
            by_name: dict[str, list[Path]] = {}
            for f in folder.iterdir():
                if f.is_file():
                    by_name.setdefault(f.name.split(".", 1)[0], []).append(f)
            for name, files in sorted(by_name.items()):
                if len(files) > 1:
                    listed = ", ".join(sorted(f.name for f in files))
                    errors.append(
                        f"{rel(folder)}: duplicate resource '{name}' ({listed}). "
                        "Delete the stale copy, e.g. `git rm` the old file."
                    )


def check_image_extensions() -> None:
    """Isi file harus sesuai ekstensinya; AAPT2 gagal bila mis. WebP dinamai .png (build release)."""
    for path in APP_SRC.glob("*/res/*/*.png"):
        with path.open("rb") as f:
            if f.read(8) != b"\x89PNG\r\n\x1a\n":
                errors.append(f"{rel(path)}: bukan file PNG asli (periksa format dan ganti ekstensinya)")


def main() -> int:
    check_duplicate_resources()
    check_image_extensions()
    main_files = iter_kt_files(MAIN_SRC)
    test_files = iter_kt_files(TEST_SRC)
    all_files = main_files + test_files

    if not all_files:
        errors.append(f"No Kotlin sources found under {rel(APP_SRC)}")
    else:
        check_duplicate_package_class(all_files)

    for path in all_files:
        text = read_text(path)
        if text is None:
            continue
        check_brace_balance(path, text)
        check_forbidden_api(path, text)
        check_orphan_composable(path, text)
        if path in test_files or "/test/" in rel(path).replace("\\", "/"):
            check_test_structure(path, text)

    for w in warnings:
        print(f"::warning::{w}")
    for e in errors:
        print(f"::error::{e}")

    print()
    print(
        f"detect-errors: {len(errors)} error(s), {len(warnings)} warning(s) "
        f"across {len(all_files)} Kotlin file(s)"
    )
    if errors:
        print("Failing CI before Gradle to avoid opaque downstream failures.")
        return 1
    print("No static structural errors detected.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
