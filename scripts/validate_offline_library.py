#!/usr/bin/env python3
"""Validate the exact offline-library ZIP before it is embedded in the APK."""
import hashlib
import json
import sys
import zipfile
from pathlib import PurePosixPath

archive_path = sys.argv[1] if len(sys.argv) > 1 else "build/FattahRah-TransportSafety-Library.zip"
root = "transport_safety_library/"
with zipfile.ZipFile(archive_path) as archive:
    names = set(archive.namelist())
    for name in names:
        normalized = name.replace("\\", "/")
        path = PurePosixPath(normalized)
        if normalized.startswith("/") or ".." in path.parts:
            raise SystemExit(f"Unsafe ZIP entry: {name}")

    manifest_name = root + "manifest.json"
    if manifest_name not in names:
        raise SystemExit(f"Missing manifest: {manifest_name}")
    manifest = json.loads(archive.read(manifest_name).decode("utf-8"))
    files = manifest.get("files")
    if not isinstance(files, list) or not files:
        raise SystemExit("Manifest has no PDF entries")

    checked = 0
    for item in files:
        filename = item.get("file", "")
        if not filename or PurePosixPath(filename).name != filename or not filename.lower().endswith(".pdf"):
            raise SystemExit(f"Invalid manifest PDF filename: {filename!r}")
        member = root + filename
        if member not in names:
            raise SystemExit(f"Missing PDF in ZIP: {member}")
        data = archive.read(member)
        if not data.startswith(b"%PDF-"):
            raise SystemExit(f"Invalid PDF header: {filename}")
        expected = item.get("sha256", "")
        if expected and hashlib.sha256(data).hexdigest().lower() != expected.lower():
            raise SystemExit(f"SHA-256 mismatch: {filename}")
        checked += 1

print(f"Offline library ZIP validated: {checked} PDFs; manifest, PDF headers and SHA-256 checks passed.")
