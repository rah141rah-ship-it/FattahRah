#!/usr/bin/env python3
"""Mirror every PDF linked from the transportsafety.ir WordPress sitemap.

The mirror is bounded, same-origin only, verifies PDF signatures, hashes each file,
and preserves the page/anchor metadata needed for offline classification.
"""
from __future__ import annotations
import concurrent.futures, hashlib, html.parser, json, os, re, sys, time, xml.etree.ElementTree as ET
from pathlib import Path
from urllib.parse import urljoin, urlparse, unquote, quote, urlunparse
from urllib.request import Request, urlopen

BASE = "https://transportsafety.ir"
SITEMAPS = [BASE + "/wp-sitemap.xml", BASE + "/sitemap_index.xml"]
FALLBACK_PAGES = [
    BASE + "/",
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
OUT = Path("build/transport_safety_library")
MAX_FILE = 100 * 1024 * 1024
MAX_TOTAL = 1024 * 1024 * 1024
MAX_PAGES = 1200
UA = "FattahRah-OfflineLibrary/1.1 (+https://github.com/rah141rah-ship-it/FattahRah)"

def get(url: str) -> bytes:
    p = urlparse(url)
    encoded = urlunparse((p.scheme, p.netloc, quote(p.path, safe="/%:@"), p.params, quote(p.query, safe="=&%:@"), p.fragment))
    req = Request(encoded, headers={"User-Agent": UA})
    with urlopen(req, timeout=35) as res:
        return res.read()

def same_origin(url: str) -> bool:
    p = urlparse(url)
    return p.scheme in ("http", "https") and p.hostname == "transportsafety.ir"

class PageParser(html.parser.HTMLParser):
    def __init__(self):
        super().__init__()
        self.title = ""
        self.in_title = False
        self.links = []
        self.anchor = None
    def handle_starttag(self, tag, attrs):
        attrs = dict(attrs)
        if tag.lower() == "title":
            self.in_title = True
        if tag.lower() == "a":
            href = attrs.get("href")
            if href:
                self.anchor = {"href": href, "text": ""}
    def handle_data(self, data):
        if self.in_title:
            self.title += data
        if self.anchor is not None:
            self.anchor["text"] += data
    def handle_endtag(self, tag):
        if tag.lower() == "title":
            self.in_title = False
        if tag.lower() == "a" and self.anchor is not None:
            self.links.append(self.anchor)
            self.anchor = None

def sitemap_locations(url: str):
    data = get(url)
    root = ET.fromstring(data)
    locs = []
    for el in root.iter():
        if el.tag.endswith("loc") and el.text:
            locs.append(el.text.strip())
    return locs

def collect_pages(errors):
    pages = set()
    sitemap_queue = list(SITEMAPS)
    seen_maps = set()
    while sitemap_queue and len(seen_maps) < 30:
        sm = sitemap_queue.pop(0)
        if sm in seen_maps:
            continue
        seen_maps.add(sm)
        try:
            locs = sitemap_locations(sm)
            for loc in locs:
                if not same_origin(loc):
                    continue
                if loc.lower().endswith(".xml"):
                    sitemap_queue.append(loc)
                elif not urlparse(loc).path.lower().endswith((".jpg",".jpeg",".png",".webp",".pdf",".zip")):
                    pages.add(loc)
        except Exception as exc:
            errors.append({"sitemap": sm, "error": str(exc)})
    if not pages:
        pages.update(FALLBACK_PAGES)
    return sorted(pages)[:MAX_PAGES]

def topic_ids(text):
    t = text.lower()
    ids = set()
    rules = [
        (r"267.?1|حریم|طرح راه ایمن|راه ایمن", ["02.01","02.02","03.01","03.03","06.01","06.02","14.03"]),
        (r"267.?2|ابنیه|پل|تونل|دیوار حایل", ["03.03","06.05","14.03"]),
        (r"267.?3|علایم|علائم|تابلو|خط.?کشی", ["04.01","04.02","04.05","04.06","14.03"]),
        (r"267.?4|تجهیزات|حاشیه ایمن|حفاظ|ضربه.?گیر", ["03.03","03.04","04.04","14.03"]),
        (r"267.?5|تاسیسات|تأسیسات|روشنایی|تجهیزات جانبی", ["02.02","03.05","14.03"]),
        (r"267.?6|بهره.?برداری|نگهداری راه|راننده حرفه", ["07.01","07.04","07.05","10.04","14.03"]),
        (r"267.?7|عملیات اجرایی|کارگاه|ایمنی کارگاه", ["08.02","08.04","08.05","04.04","14.03"]),
        (r"370|نگهداری.*علایم|نگهداری.*علائم", ["04.06","07.01","07.05","14.05"]),
        (r"معابر شهری|شهری|آرام.?سازی|سرعت.?گیر|سرعت.?کاه", ["05.02","05.03","11.02","11.03","14.04"]),
        (r"دوچرخه|پیاده|عابر", ["11.02","14.04"]),
        (r"طرح هندسی|تقاطع|دوربرگردان|راه شهری", ["06.01","06.02","06.03","06.04","11.02","14.03"]),
        (r"حریم راه|حریم راه.?آهن", ["02.01","02.02","02.03","14.03"]),
        (r"تصادف|سانحه|ایمنی راه", ["03.01","03.02","03.06","14.03"]),
    ]
    for pattern, values in rules:
        if re.search(pattern, t):
            ids.update(values)
    return sorted(ids or {"14.06"})

def classify_category(text):
    t = text.lower()
    if re.search(r"رأی|دادنامه|دیوان عدالت|نظریه حقوقی|آرای قضایی", t):
        return "آرای قضایی و نظریات حقوقی"
    if re.search(r"قانون|مصوبه|مقررات مصوب|تصویب.?نامه", t):
        return "قوانین و مقررات"
    if re.search(r"آیین.?نامه|دستورالعمل اجرایی|بخشنامه", t):
        return "آیین‌نامه‌ها"
    if re.search(r"آمار|گزارش|پژوهش|مطالعه", t):
        return "گزارش‌ها و داده‌های ایمنی"
    return "ضوابط، نشریات و استانداردهای فنی"

def safe_name(url):
    name = unquote(os.path.basename(urlparse(url).path)) or "document.pdf"
    name = re.sub(r"[^A-Za-z0-9._-]+", "_", name)
    if not name.lower().endswith(".pdf"):
        name += ".pdf"
    if len(name) > 90:
        stem, ext = os.path.splitext(name)
        name = stem[:70] + ext
    return name

def main():
    OUT.mkdir(parents=True, exist_ok=True)
    errors = []
    pages = collect_pages(errors)
    page_meta = {}
    def read_page(url):
        parser = PageParser()
        parser.feed(get(url).decode("utf-8", "replace"))
        return url, parser.title.strip(), parser.links
    with concurrent.futures.ThreadPoolExecutor(max_workers=10) as pool:
        futures = {pool.submit(read_page, p): p for p in pages}
        for fut in concurrent.futures.as_completed(futures):
            page = futures[fut]
            try:
                url, title, links = fut.result()
                page_meta[url] = (title, links)
            except Exception as exc:
                errors.append({"page": page, "error": str(exc)})

    found = {}
    for page, (page_title, links) in page_meta.items():
        for link in links:
            absolute = urljoin(page, link["href"]).split("#",1)[0]
            p = urlparse(absolute)
            if same_origin(absolute) and p.path.lower().endswith(".pdf"):
                found.setdefault(absolute, []).append({
                    "source_page": page,
                    "source_page_title": page_title,
                    "link_title": re.sub(r"\s+", " ", link["text"]).strip()
                })

    manifest = {
        "library": "فتاح‌راه | کتابخانه آفلاین transportsafety.ir",
        "source": BASE,
        "generated_utc": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime()),
        "pages_discovered": len(pages),
        "pages_read": len(page_meta),
        "method": "PDF links crawled from same-origin WordPress sitemap pages",
        "files": [],
        "errors": errors,
        "failed_downloads": []
    }
    total = 0
    used = set()
    for url in sorted(found):
        try:
            data = get(url)
            if not data.startswith(b"%PDF-"):
                raise ValueError("response is not a PDF")
            if len(data) > MAX_FILE or total + len(data) > MAX_TOTAL:
                raise ValueError("configured library size limit exceeded")
            name = safe_name(url)
            if name in used:
                stem, ext = os.path.splitext(name)
                name = f"{stem}_{hashlib.sha256(url.encode()).hexdigest()[:10]}{ext}"
            used.add(name)
            (OUT / name).write_bytes(data)
            total += len(data)
            sources = found[url]
            primary = max(sources, key=lambda x: len(x["link_title"]))
            label = primary["link_title"] or primary["source_page_title"] or name
            combined = " ".join(x["source_page_title"] + " " + x["link_title"] for x in sources)
            manifest["files"].append({
                "file": name,
                "title": label,
                "source_url": url,
                "source_pages": sources,
                "category": classify_category(combined + " " + name),
                "topic_ids": topic_ids(combined + " " + name),
                "bytes": len(data),
                "sha256": hashlib.sha256(data).hexdigest()
            })
            print(f"OK {name} | {label[:90]} | {len(data)} bytes")
        except Exception as exc:
            manifest["failed_downloads"].append({"url": url, "error": str(exc)})
            print(f"SKIP {url}: {exc}", file=sys.stderr)

    (OUT / "manifest.json").write_text(json.dumps(manifest, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"Pages: {len(page_meta)}/{len(pages)}; PDFs: {len(manifest['files'])}; total bytes: {total}; failed PDFs: {len(manifest['failed_downloads'])}")
    if not manifest["files"]:
        raise SystemExit("No PDF files downloaded; refusing to publish an empty library.")
    if manifest["failed_downloads"]:
        print("WARNING: Some PDFs failed; inspect manifest.json and job logs.", file=sys.stderr)

if __name__ == "__main__":
    main()
