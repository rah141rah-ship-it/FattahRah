#!/usr/bin/env python3
"""Download the public PDF files linked from the curated transportsafety.ir library pages.

Only same-origin PDF links are accepted. Every file is checked for a PDF signature,
hashed, and recorded in manifest.json. The script intentionally does not scrape
or mirror the entire website.
"""
from __future__ import annotations
import hashlib, html.parser, json, os, re, sys, time
from pathlib import Path
from urllib.parse import urljoin, urlparse, unquote, quote, urlunparse
from urllib.request import Request, urlopen

BASE = "https://transportsafety.ir"
PAGES = [
    BASE + "/آیین-نامه-ها-ی-ایمنی-راه-کشور-ایران/",
    BASE + "/آیین-نامه-ایمنی-راه-طرح-راه-ایمن-نشریه-1-267-نسخه-جدید/",
    BASE + "/آیین-نامه-ایمنی-ابنیه-فنی/",
    BASE + "/آیین-نامه-علایم-ایمنی-راه-نشریه-3-267/",
    BASE + "/آیین-نامه-تجهیزات-ایمنی-راه-نشریه-4-267/",
    BASE + "/آیین-نامه-تاسیسات-ایمنی-راه-نشریه-5-267/",
    BASE + "/آیین-نامه-ایمنی-بهره-برداری-نشریه-6-267/",
    BASE + "/آیین-نامه-ایمنی-راه-در-عملیات-اجرایی-نشریه-7-267/",
    BASE + "/راهنمای-نگهداری-از-علائم-و-تجهیزات-ایمنی-راه-نشریه-370/",
    BASE + "/قوانین-و-ضوابط-ایمنی-معابر-شهری/",
    BASE + "/قانون-حریم-راه-ها/",
]
# Known direct files confirmed on the source site; page crawling discovers the rest.
KNOWN = [
    BASE + "/wp-content/uploads/2015/06/2672.pdf",
    BASE + "/wp-content/uploads/2016/09/Code267-1_r1-950220final.pdf",
    BASE + "/wp-content/uploads/2019/12/Code267-3.pdf",
    BASE + "/wp-content/uploads/2015/06/2677.pdf",  # legacy edition; retained separately
]
OUT = Path("build/transport_safety_library")
MAX_FILE = 80 * 1024 * 1024
MAX_TOTAL = 450 * 1024 * 1024
UA = "FattahRah-OfflineLibrary/1.0 (+https://github.com/rah141rah-ship-it/FattahRah)"

class Links(html.parser.HTMLParser):
    def __init__(self):
        super().__init__()
        self.hrefs = []
    def handle_starttag(self, tag, attrs):
        if tag.lower() == "a":
            href = dict(attrs).get("href")
            if href:
                self.hrefs.append(href)

def get(url: str) -> bytes:
    parsed = urlparse(url)
    encoded_path = quote(parsed.path, safe="/%:@")
    encoded_query = quote(parsed.query, safe="=&%:@")
    encoded_url = urlunparse((parsed.scheme, parsed.netloc, encoded_path, parsed.params, encoded_query, parsed.fragment))
    req = Request(encoded_url, headers={"User-Agent": UA})
    with urlopen(req, timeout=45) as res:
        return res.read()

def safe_name(url: str) -> str:
    name = unquote(os.path.basename(urlparse(url).path)) or "document.pdf"
    name = re.sub(r"[^A-Za-z0-9._-]+", "_", name)
    if not name.lower().endswith(".pdf"):
        name += ".pdf"
    return name[:120]

def main():
    OUT.mkdir(parents=True, exist_ok=True)
    found = set(KNOWN)
    page_errors = []
    for page in PAGES:
        try:
            parser = Links()
            parser.feed(get(page).decode("utf-8", "replace"))
            for href in parser.hrefs:
                absolute = urljoin(page, href)
                parsed = urlparse(absolute)
                if parsed.scheme in ("http", "https") and parsed.hostname == "transportsafety.ir" and parsed.path.lower().endswith(".pdf"):
                    found.add(absolute.split("#", 1)[0])
        except Exception as exc:
            page_errors.append({"page": page, "error": str(exc)})

    manifest = {
        "library": "فتاح‌راه | مجموعه اسناد فنی transportsafety.ir",
        "source": BASE,
        "generated_utc": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime()),
        "method": "PDF links extracted from curated source pages; known direct PDF links included",
        "files": [],
        "page_errors": page_errors,
        "failed_downloads": [],
    }
    total = 0
    used_names = set()
    for url in sorted(found):
        try:
            data = get(url)
            if not data.startswith(b"%PDF-"):
                raise ValueError("Response is not a PDF")
            if len(data) > MAX_FILE:
                raise ValueError(f"File exceeds {MAX_FILE} byte limit")
            if total + len(data) > MAX_TOTAL:
                raise ValueError(f"Library total would exceed {MAX_TOTAL} byte limit")
            name = safe_name(url)
            stem, ext = os.path.splitext(name)
            if name in used_names:
                name = f"{stem}_{hashlib.sha256(url.encode()).hexdigest()[:8]}{ext}"
            used_names.add(name)
            (OUT / name).write_bytes(data)
            total += len(data)
            manifest["files"].append({
                "file": name, "source_url": url, "bytes": len(data),
                "sha256": hashlib.sha256(data).hexdigest(),
            })
            print(f"OK {name} ({len(data)} bytes)")
        except Exception as exc:
            manifest["failed_downloads"].append({"url": url, "error": str(exc)})
            print(f"SKIP {url}: {exc}", file=sys.stderr)

    (OUT / "manifest.json").write_text(json.dumps(manifest, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"Downloaded {len(manifest['files'])} PDF(s), {total} bytes.")
    if not manifest["files"]:
        raise SystemExit("No PDF files were downloaded; refusing to publish an empty library pack.")

if __name__ == "__main__":
    main()
