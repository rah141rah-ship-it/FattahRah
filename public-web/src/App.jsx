import { useEffect, useMemo, useState } from "react";

const API_BASE = (import.meta.env.VITE_API_BASE_URL || "").replace(/\/$/, "");
const DATA_CACHE = "fattahrah-public-data-v1";
const PDF_CACHE = "fattahrah-offline-pdfs-v1";
const statusLabels = {
  VERIFIED: "معتبر",
  AMENDED: "اصلاح‌شده",
  REPEALED: "منسوخ",
  UNVERIFIED: "بررسی‌نشده"
};

function App() {
  const [documents, setDocuments] = useState([]);
  const [query, setQuery] = useState("");
  const [submittedQuery, setSubmittedQuery] = useState("");
  const [selected, setSelected] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [offset, setOffset] = useState(0);
  const [hasMore, setHasMore] = useState(false);
  const [apiReady, setApiReady] = useState(Boolean(API_BASE));
  const [offlineNotice, setOfflineNotice] = useState("");
  const [offlinePdfBlob, setOfflinePdfBlob] = useState(null);
  const [offlinePdfUrl, setOfflinePdfUrl] = useState("");
  const [offlineSaving, setOfflineSaving] = useState(false);
  const [offlineError, setOfflineError] = useState("");
  const pageSize = 20;

  const endpoint = useMemo(() => {
    if (!API_BASE) return "";
    if (submittedQuery) return `${API_BASE}/api/v1/documents/search?q=${encodeURIComponent(submittedQuery)}&limit=${pageSize}&offset=${offset}`;
    return `${API_BASE}/api/v1/documents?limit=${pageSize}&offset=${offset}`;
  }, [submittedQuery, offset]);

  useEffect(() => {
    if (!endpoint) return;
    const controller = new AbortController();
    setLoading(true);
    setError("");
    fetch(endpoint, { signal: controller.signal, headers: { Accept: "application/json" } })
      .then(async response => {
        const data = await response.json().catch(() => ({}));
        if (!response.ok) throw new Error(data.message || `خطای سرور (${response.status})`);
        return data;
      })
      .then(async data => {
        const items = Array.isArray(data.items) ? data.items : [];
        setDocuments(items);
        setHasMore(items.length === pageSize);
        setApiReady(true);
        setOfflineNotice("");
        if ("caches" in window) {
          try {
            const cache = await caches.open(DATA_CACHE);
            await cache.put(endpoint, new Response(JSON.stringify(data), {
              headers: { "Content-Type": "application/json" }
            }));
          } catch {}
        }
      })
      .catch(async err => {
        if (err.name === "AbortError") return;
        try {
          if ("caches" in window) {
            const cache = await caches.open(DATA_CACHE);
            const saved = await cache.match(endpoint);
            if (saved) {
              const data = await saved.json();
              const items = Array.isArray(data.items) ? data.items : [];
              setDocuments(items);
              setHasMore(items.length === pageSize);
              setApiReady(true);
              setError("");
              setOfflineNotice("اتصال اینترنت برقرار نیست؛ آخرین فهرست ذخیره‌شده نمایش داده می‌شود.");
              return;
            }
          }
        } catch {}
        setError(err.message || "ارتباط با سرویس برقرار نشد.");
      })
      .finally(() => setLoading(false));
    return () => controller.abort();
  }, [endpoint]);

  async function openDocument(document) {
    if (!API_BASE) return;
    const url = `${API_BASE}/api/v1/documents/${document.id}`;
    setSelected({ ...document, loading: true });
    try {
      const response = await fetch(url, { headers: { Accept: "application/json" } });
      const data = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error(data.message || "دریافت متن سند ناموفق بود.");
      if ("caches" in window) {
        try {
          const cache = await caches.open(DATA_CACHE);
          await cache.put(url, new Response(JSON.stringify(data), {
            headers: { "Content-Type": "application/json" }
          }));
        } catch {}
      }
      setOfflineNotice("");
      setSelected(data);
    } catch (err) {
      try {
        if ("caches" in window) {
          const cache = await caches.open(DATA_CACHE);
          const saved = await cache.match(url);
          if (saved) {
            setOfflineNotice("این شناسنامه از نسخه ذخیره‌شده آفلاین باز شده است.");
            setSelected(await saved.json());
            return;
          }
        }
      } catch {}
      setSelected({ ...document, error: err.message || "دریافت سند ناموفق بود." });
    }
  }

  const selectedPdfUrl = selected?.id && selected?.pdf_available
    ? `${API_BASE}/api/v1/documents/${selected.id}/pdf`
    : "";

  useEffect(() => {
    let active = true;
    setOfflinePdfBlob(null);
    setOfflineError("");
    if (!selectedPdfUrl || !("caches" in window)) return () => { active = false; };
    caches.open(PDF_CACHE)
      .then(cache => cache.match(selectedPdfUrl))
      .then(response => response ? response.blob() : null)
      .then(blob => { if (active) setOfflinePdfBlob(blob); })
      .catch(() => {});
    return () => { active = false; };
  }, [selectedPdfUrl]);

  useEffect(() => {
    if (!offlinePdfBlob) {
      setOfflinePdfUrl("");
      return;
    }
    const url = URL.createObjectURL(offlinePdfBlob);
    setOfflinePdfUrl(url);
    return () => URL.revokeObjectURL(url);
  }, [offlinePdfBlob]);

  async function savePdfOffline() {
    if (!selectedPdfUrl || !("caches" in window)) {
      setOfflineError("ذخیره آفلاین در این مرورگر پشتیبانی نمی‌شود.");
      return;
    }
    setOfflineSaving(true);
    setOfflineError("");
    try {
      const response = await fetch(selectedPdfUrl, { headers: { Accept: "application/pdf" } });
      if (!response.ok) throw new Error(`دریافت PDF ناموفق بود: ${response.status}`);
      const contentType = response.headers.get("content-type") || "";
      if (!contentType.includes("application/pdf")) throw new Error("پاسخ سرور فایل PDF معتبر نیست.");
      const blob = await response.blob();
      if (!blob.size || blob.size > 25 * 1024 * 1024) throw new Error("حجم PDF خارج از محدوده ذخیره آفلاین است.");
      const cache = await caches.open(PDF_CACHE);
      await cache.put(selectedPdfUrl, new Response(blob, {
        headers: { "Content-Type": "application/pdf", "Content-Length": String(blob.size) }
      }));
      setOfflinePdfBlob(blob);
    } catch (err) {
      setOfflineError(err.message || "ذخیره آفلاین PDF ناموفق بود؛ فضای ذخیره‌سازی مرورگر را بررسی کنید.");
    } finally {
      setOfflineSaving(false);
    }
  }

  async function removePdfOffline() {
    try {
      const cache = await caches.open(PDF_CACHE);
      await cache.delete(selectedPdfUrl);
      setOfflinePdfBlob(null);
      setOfflineError("");
    } catch (err) {
      setOfflineError(err.message || "حذف نسخه آفلاین ناموفق بود.");
    }
  }

  function search(event) {
    event.preventDefault();
    const clean = query.trim();
    if (clean && clean.length < 2) {
      setError("برای جست‌وجو دست‌کم دو نویسه وارد کنید.");
      return;
    }
    setOffset(0);
    setSubmittedQuery(clean);
    setSelected(null);
  }

  function clearSearch() {
    setQuery("");
    setSubmittedQuery("");
    setOffset(0);
    setSelected(null);
  }

  return (
    <div className="site-shell">
      <header className="site-header">
        <a className="brand" href="/" aria-label="صفحه اصلی فتاح‌راه">
          <span className="brand-symbol">F</span>
          <span><strong>فتاح‌راه</strong><small>دانش راه، قانون راه، ایمنی راه</small></span>
        </a>
        <a className="header-link" href="#documents">کتابخانه اسناد</a>
      </header>

      <main>
        <section className="hero">
          <div className="hero-copy">
            <span className="eyebrow">FATTAH RAH · KNOWLEDGE FOR SAFER ROADS</span>
            <h1>قوانین راه را<br /><em>دقیق و مستند</em> پیدا کنید.</h1>
            <p>مرجع تخصصی قوانین، آیین‌نامه‌ها، دستورالعمل‌ها و ضوابط حوزه راه، راهداری و حمل‌ونقل جاده‌ای ایران.</p>
            <form className="search-box" onSubmit={search}>
              <span className="search-icon" aria-hidden="true">⌕</span>
              <input value={query} onChange={event => setQuery(event.target.value)} placeholder="عنوان، شماره، موضوع یا عبارت موردنظر…" aria-label="عبارت جست‌وجو" />
              <button type="submit" disabled={loading}>جست‌وجو</button>
            </form>
            <div className="hero-note"><span className="dot" /> اسناد منتشرشده با مشخصات منبع و وضعیت حقوقی</div>
          </div>
          <div className="hero-art" aria-hidden="true">
            <div className="road-card"><div className="road-line" /><div className="road-center" /><div className="book-mark">F</div><span className="art-caption">قانون · راه · ایمنی</span></div>
          </div>
        </section>

        <section className="principles" aria-label="اصول فتاح‌راه">
          <article><span>۰۱</span><div><strong>منبع قابل بررسی</strong><p>هر سند همراه با مرجع و نشانی منبع</p></div></article>
          <article><span>۰۲</span><div><strong>نسخه‌بندی حقوقی</strong><p>حفظ تاریخچه و تغییرات اسناد</p></div></article>
          <article><span>۰۳</span><div><strong>وضعیت شفاف</strong><p>تفکیک سند معتبر از بررسی‌نشده</p></div></article>
        </section>

        <section className="library" id="documents">
          <div className="section-heading">
            <div><span className="eyebrow">DOCUMENT LIBRARY</span><h2>{submittedQuery ? "نتایج جست‌وجو" : "کتابخانه قوانین و مقررات"}</h2><p>فقط اسنادی نمایش داده می‌شوند که در سامانه منتشر شده باشند.</p></div>
            {submittedQuery && <button className="text-button" onClick={clearSearch}>نمایش همه اسناد</button>}
          </div>

          {!apiReady && <div className="notice"><strong>سرویس مرکزی هنوز پیکربندی نشده است.</strong><p>پس از استقرار API و تنظیم VITE_API_BASE_URL، فهرست اسناد منتشرشده در این بخش نمایش داده می‌شود. هیچ سند نمونه یا ساختگی به‌عنوان قانون درج نشده است.</p></div>}
          {error && <div className="notice error"><strong>دریافت اطلاعات ناموفق بود</strong><p>{error}</p></div>}
      {offlineNotice && <div className="notice offline-notice">{offlineNotice}</div>}
          {loading && <div className="loading"><span /> در حال دریافت اسناد…</div>}
          {!loading && apiReady && !error && documents.length === 0 && <div className="empty"><strong>سندی برای نمایش وجود ندارد.</strong><p>{submittedQuery ? "عبارت دیگری را جست‌وجو کنید." : "پس از انتشار نخستین اسناد، فهرست آن‌ها در اینجا نمایش داده می‌شود."}</p></div>}

          <div className="document-grid">
            {documents.map(document => (
              <button className="document-card" key={document.id} onClick={() => openDocument(document)}>
                <span className="doc-type">سند حقوقی · {document.category || "دسته‌بندی نشده"}</span>
                <strong>{document.title}</strong>
                <span className="doc-meta">{document.issuer || "مرجع صادرکننده نامشخص"}{document.document_number ? ` · شماره ${document.document_number}` : ""}</span>
                <span className={`status status-${document.status || "UNVERIFIED"}`}>{statusLabels[document.status] || "وضعیت نامشخص"}</span>
                <span className="open-label">مشاهده شناسنامه و متن <b>←</b></span>
              </button>
            ))}
          </div>

          {apiReady && documents.length > 0 && <div className="pagination">
            <button disabled={offset === 0 || loading} onClick={() => setOffset(Math.max(0, offset - pageSize))}>قبلی</button>
            <span>نمایش {offset + 1} تا {offset + documents.length}</span>
            <button disabled={!hasMore || loading} onClick={() => setOffset(offset + pageSize)}>بعدی</button>
          </div>}
        </section>
      </main>

      <footer className="site-footer">
        <div className="footer-brand"><span className="brand-symbol">F</span><div><strong>فتاح‌راه</strong><small>دانش راه، قانون راه، ایمنی راه</small></div></div>
        <p>طراح و صاحب ایده: مهدی فتاحی</p>
        <span>مرجع تخصصی قوانین و مقررات راه و راهداری ایران</span>
      </footer>

      {selected && <div className="modal-backdrop" onMouseDown={event => { if (event.target === event.currentTarget) setSelected(null); }}>
        <section className="document-modal" role="dialog" aria-modal="true" aria-label="متن سند">
          <div className="modal-head"><div><span className="eyebrow">DOCUMENT DETAILS</span><h2>{selected.title}</h2></div><button className="close-button" onClick={() => setSelected(null)} aria-label="بستن">×</button></div>
          {selected.loading ? <div className="loading"><span /> در حال دریافت متن سند…</div> : selected.error ? <div className="notice error">{selected.error}</div> : <>
            <div className="detail-grid">
              <div><small>مرجع صادرکننده</small><strong>{selected.issuer || "—"}</strong></div>
              <div><small>شماره سند</small><strong>{selected.document_number || "—"}</strong></div>
              <div><small>دسته‌بندی</small><strong>{selected.category || "—"}</strong></div>
              <div><small>وضعیت حقوقی</small><strong>{statusLabels[selected.status] || "نامشخص"}</strong></div>
              <div><small>شماره نسخه</small><strong>{selected.version_number || "—"}</strong></div>
              <div><small>تاریخ اثرگذاری</small><strong>{selected.effective_from || selected.effective_date || "—"}</strong></div>
            </div>
            <div className="source-row">
              <span>منبع: {selected.source_name || "ثبت نشده"}</span>
              <div className="source-actions">
                {selected.pdf_available && <a href={selectedPdfUrl} target="_blank" rel="noreferrer">مشاهده PDF اصلی ↗</a>}
                {selected.pdf_available && (offlinePdfUrl
                  ? <><a href={offlinePdfUrl} target="_blank" rel="noreferrer">بازکردن PDF آفلاین ↗</a><button className="offline-button subtle" onClick={removePdfOffline}>حذف نسخه آفلاین</button></>
                  : <button className="offline-button" onClick={savePdfOffline} disabled={offlineSaving}>{offlineSaving ? "در حال ذخیره…" : "ذخیره PDF برای مطالعه آفلاین"}</button>)}
                {selected.source_url && <a href={selected.source_url} target="_blank" rel="noreferrer">مشاهده منبع اصلی ↗</a>}
              </div>
            </div>
            {offlineError && <div className="notice error offline-error">{offlineError}</div>}
            <article className="document-body">{selected.body_text || "متن این سند در پایگاه داده ثبت نشده است."}</article>
          </>}
        </section>
      </div>}
    </div>
  );
}

export default App;