import { useCallback, useEffect, useState } from "react";
import { UserManager, WebStorageStateStore } from "oidc-client-ts";

const env = import.meta.env;
const apiBase = (env.VITE_API_BASE_URL || "").replace(/\/$/, "");
const oidcReady = Boolean(env.VITE_OIDC_ISSUER && env.VITE_OIDC_CLIENT_ID && env.VITE_OIDC_REDIRECT_URI);
const manager = oidcReady ? new UserManager({
  authority: env.VITE_OIDC_ISSUER,
  client_id: env.VITE_OIDC_CLIENT_ID,
  redirect_uri: env.VITE_OIDC_REDIRECT_URI,
  post_logout_redirect_uri: env.VITE_OIDC_LOGOUT_REDIRECT_URI || window.location.origin,
  response_type: "code",
  scope: "openid profile email",
  userStore: new WebStorageStateStore({ store: window.sessionStorage }),
  automaticSilentRenew: false,
  loadUserInfo: true
}) : null;

const labels = {
  DRAFT: "پیش‌نویس",
  IN_REVIEW: "در انتظار بازبینی",
  APPROVED: "تأییدشده",
  REJECTED: "ردشده",
  PUBLISHED: "منتشرشده",
  ARCHIVED: "بایگانی‌شده",
  VERIFIED: "معتبر",
  AMENDED: "اصلاح‌شده",
  REPEALED: "منسوخ"
};

function App() {
  const [user, setUser] = useState(null);
  const [session, setSession] = useState(null);
  const [documents, setDocuments] = useState([]);
  const [versions, setVersions] = useState([]);
  const [selectedDocument, setSelectedDocument] = useState("");
  const [selectedVersion, setSelectedVersion] = useState(null);
  const [statusFilter, setStatusFilter] = useState("ALL");
  const [notice, setNotice] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const [reviewReason, setReviewReason] = useState("");
  const [effectiveFrom, setEffectiveFrom] = useState("");
  const [legalStatus, setLegalStatus] = useState("VERIFIED");
  const [draft, setDraft] = useState({
    title: "", category: "", issuer: "", documentNumber: "",
    approvalDate: "", publicationDate: "", effectiveDate: "",
    sourceName: "روزنامه رسمی", sourceUrl: "", bodyText: "",
    changeSummary: "نسخه اولیه"
  });
  const [versionDraft, setVersionDraft] = useState({
    sourceName: "روزنامه رسمی", sourceUrl: "", bodyText: "", changeSummary: ""
  });

  const roles = session?.roles || [];
  const canEdit = roles.includes("editor") || roles.includes("admin");
  const canReview = roles.includes("reviewer") || roles.includes("admin");
  const canPublish = roles.includes("publisher") || roles.includes("admin");

  const api = useCallback(async (path, options = {}) => {
    if (!apiBase) throw new Error("نشانی API در تنظیمات محیطی تعریف نشده است.");
    if (!user?.access_token) throw new Error("نشست ورود معتبر نیست؛ دوباره وارد شوید.");
    const response = await fetch(`${apiBase}${path}`, {
      ...options,
      headers: {
        ...(options.body instanceof FormData ? {} : { "Content-Type": "application/json" }),
        Authorization: `Bearer ${user.access_token}`,
        ...(options.headers || {})
      }
    });
    const data = await response.json().catch(() => ({}));
    if (!response.ok) throw new Error(data.message || `خطای سرور: ${response.status}`);
    return data;
  }, [user]);

  const refresh = useCallback(async () => {
    const [me, docs, versionsResult] = await Promise.all([
      api("/api/v1/admin/session"),
      api("/api/v1/admin/documents"),
      api(`/api/v1/admin/versions?status=${encodeURIComponent(statusFilter)}`)
    ]);
    setSession(me);
    setDocuments(docs.items || []);
    setVersions(versionsResult.items || []);
  }, [api, statusFilter]);

  useEffect(() => {
    let active = true;
    async function initialize() {
      if (!manager) return;
      try {
        if (window.location.pathname === "/auth/callback") {
          const callbackUser = await manager.signinRedirectCallback();
          window.history.replaceState({}, "", "/");
          if (active) setUser(callbackUser);
        } else {
          const currentUser = await manager.getUser();
          if (active) setUser(currentUser && !currentUser.expired ? currentUser : null);
        }
      } catch (err) {
        if (active) setError(err.message || "ورود ناموفق بود.");
        window.history.replaceState({}, "", "/");
      }
    }
    initialize();
    return () => { active = false; };
  }, []);

  useEffect(() => {
    if (!user) return;
    let active = true;
    setBusy(true);
    refresh().catch(err => { if (active) setError(err.message); })
      .finally(() => { if (active) setBusy(false); });
    return () => { active = false; };
  }, [user, refresh]);

  const updateDraft = (key, value) => setDraft(current => ({ ...current, [key]: value }));
  const updateVersionDraft = (key, value) => setVersionDraft(current => ({ ...current, [key]: value }));

  async function runAction(action, successText) {
    setBusy(true); setError(""); setNotice("");
    try {
      await action();
      setNotice(successText);
      setSelectedVersion(null);
      await refresh();
    } catch (err) {
      setError(err.message || "عملیات انجام نشد.");
    } finally {
      setBusy(false);
    }
  }

  async function createDocument(event) {
    event.preventDefault();
    await runAction(async () => {
      await api("/api/v1/admin/documents", { method: "POST", body: JSON.stringify(draft) });
      setDraft({
        title: "", category: "", issuer: "", documentNumber: "",
        approvalDate: "", publicationDate: "", effectiveDate: "",
        sourceName: "روزنامه رسمی", sourceUrl: "", bodyText: "",
        changeSummary: "نسخه اولیه"
      });
    }, "پیش‌نویس سند ثبت شد.");
  }

  async function createVersion(event) {
    event.preventDefault();
    if (!selectedDocument) return setError("ابتدا سند موردنظر را انتخاب کنید.");
    await runAction(async () => {
      await api(`/api/v1/admin/documents/${selectedDocument}/versions`, {
        method: "POST", body: JSON.stringify(versionDraft)
      });
      setVersionDraft({ sourceName: "روزنامه رسمی", sourceUrl: "", bodyText: "", changeSummary: "" });
    }, "نسخه پیشنهادی جدید ثبت شد.");
  }

  async function submitVersion(id) {
    await runAction(() => api(`/api/v1/admin/versions/${id}/submit`, { method: "POST", body: "{}" }), "نسخه برای بازبینی ارسال شد.");
  }

  async function watchOcr(assetId) {
    for (let attempt = 0; attempt < 180; attempt += 1) {
      await new Promise(resolve => setTimeout(resolve, 5000));
      try {
        const status = await api(`/api/v1/admin/pdf-assets/${assetId}/ocr-status`);
        if (status.ocr_status === "COMPLETED") {
          setNotice("OCR فارسی تکمیل شد و متن به پیش‌نویس افزوده شد. نسخه هنوز منتشر نشده است.");
          await refresh();
          return;
        }
        if (status.ocr_status === "FAILED") {
          setNotice(`OCR انجام نشد: ${status.ocr_error || "خطای پردازش"}. متن قبلی پیش‌نویس حفظ شده است.`);
          return;
        }
        setNotice("PDF ذخیره شد؛ OCR فارسی در صف پردازش است…");
      } catch {
        return;
      }
    }
    setNotice("پردازش OCR همچنان ادامه دارد. برای مشاهده وضعیت، صفحه را به‌روزرسانی کنید.");
  }

  async function uploadPdf(documentId, versionId, file) {
    if (!file) return;
    if (file.type !== "application/pdf" && !file.name.toLowerCase().endsWith(".pdf")) {
      setError("فقط فایل PDF انتخاب کنید.");
      return;
    }
    const form = new FormData();
    form.append("file", file);
    setBusy(true); setError(""); setNotice("");
    try {
      const result = await api(`/api/v1/admin/documents/${documentId}/versions/${versionId}/pdf`, {
        method: "POST",
        body: form
      });
      if (result.duplicate) {
        setNotice("این PDF قبلاً برای همین نسخه ثبت شده است.");
      } else if (result.ocr_status === "PENDING") {
        setNotice("PDF ذخیره شد؛ OCR فارسی در صف پردازش قرار گرفت.");
        void watchOcr(result.asset_id);
      } else {
        setNotice("PDF ذخیره و متن آن به پیش‌نویس افزوده شد. نسخه هنوز منتشر نشده است.");
      }
      await refresh();
    } catch (err) {
      setError(err.message || "بارگذاری PDF ناموفق بود.");
    } finally {
      setBusy(false);
    }
  }

  async function reviewVersion(id, decision) {
    if (reviewReason.trim().length < 5) return setError("دلیل بازبینی باید حداقل ۵ نویسه باشد.");
    await runAction(() => api(`/api/v1/admin/versions/${id}/review`, {
      method: "POST", body: JSON.stringify({ decision, reason: reviewReason })
    }), decision === "APPROVED" ? "نسخه تأیید شد." : "نسخه رد شد.");
    setReviewReason("");
  }

  async function publishVersion(id) {
    await runAction(() => api(`/api/v1/admin/versions/${id}/publish`, {
      method: "POST", body: JSON.stringify({ legalStatus, effectiveFrom })
    }), "نسخه منتشر شد.");
  }

  async function showVersion(id) {
    setError("");
    try {
      const data = await api(`/api/v1/admin/versions/${id}`);
      setSelectedVersion(data);
    } catch (err) { setError(err.message); }
  }

  async function signOut() {
    if (!manager) return;
    await manager.signoutRedirect();
  }

  const displayName = user?.profile?.name || user?.profile?.email || session?.subject || "کاربر واردشده";

  if (!oidcReady || !apiBase) {
    return <main className="setup-shell">
      <section className="setup-card">
        <div className="brand-mark">F</div>
        <h1>پنل مدیریت فتاح‌راه</h1>
        <p>تنظیمات اتصال امن هنوز تکمیل نشده است.</p>
        <p className="muted">فایل admin-web/.env.example را به .env.local کپی کنید و نشانی API، صادرکننده OIDC، شناسه عمومی کلاینت و نشانی بازگشت را وارد کنید. هیچ Client Secret نباید در این برنامه مرورگری قرار گیرد.</p>
      </section>
    </main>;
  }

  if (!user) {
    return <main className="setup-shell">
      <section className="setup-card">
        <div className="brand-mark">F</div>
        <p className="eyebrow">FATTAH RAH</p>
        <h1>پنل مدیریت فتاح‌راه</h1>
        <p>مدیریت پیش‌نویس‌ها، بازبینی حقوقی و انتشار نسخه‌های اسناد.</p>
        {error && <div className="alert error">{error}</div>}
        <button className="primary wide" onClick={() => manager.signinRedirect()}>ورود امن سازمانی</button>
        <p className="muted small">ورود از طریق ارائه‌دهنده هویت سازمانی و استاندارد OIDC انجام می‌شود.</p>
      </section>
    </main>;
  }

  return <div className="app-shell">
    <header className="topbar">
      <div className="brand-lockup"><div className="brand-mark small-mark">F</div><div><strong>فتاح‌راه</strong><span>پنل مدیریت اسناد</span></div></div>
      <div className="account"><span>{displayName}</span><button className="ghost" onClick={signOut}>خروج</button></div>
    </header>

    <main className="content">
      <section className="page-heading">
        <div><p className="eyebrow">DOCUMENT GOVERNANCE</p><h1>مرکز مدیریت و انتشار</h1><p className="muted">ثبت، بررسی و انتشار نسخه‌های مستند با ثبت رویدادهای ممیزی</p></div>
        <button className="ghost" disabled={busy} onClick={() => runAction(refresh, "اطلاعات به‌روزرسانی شد.")}>به‌روزرسانی</button>
      </section>

      {error && <div className="alert error">{error}</div>}
      {notice && <div className="alert success">{notice}</div>}
      {busy && <div className="busy-line">در حال پردازش…</div>}

      <section className="stats">
        <div className="stat"><span>کل اسناد</span><strong>{documents.length}</strong></div>
        <div className="stat"><span>در انتظار بازبینی</span><strong>{versions.filter(v => v.review_status === "IN_REVIEW").length}</strong></div>
        <div className="stat"><span>تأییدشده</span><strong>{versions.filter(v => v.review_status === "APPROVED").length}</strong></div>
      </section>

      {canEdit && <section className="panel">
        <div className="panel-title"><div><h2>ثبت سند جدید</h2><p className="muted">سند تا زمان تأیید و انتشار برای عموم نمایش داده نمی‌شود.</p></div></div>
        <form className="form-grid" onSubmit={createDocument}>
          <label>عنوان سند<input required value={draft.title} onChange={e => updateDraft("title",e.target.value)} /></label>
          <label>موضوع / دسته‌بندی<input required value={draft.category} onChange={e => updateDraft("category",e.target.value)} /></label>
          <label>مرجع تصویب یا صادرکننده<input required value={draft.issuer} onChange={e => updateDraft("issuer",e.target.value)} /></label>
          <label>شماره سند<input value={draft.documentNumber} onChange={e => updateDraft("documentNumber",e.target.value)} /></label>
          <label>تاریخ تصویب<input value={draft.approvalDate} onChange={e => updateDraft("approvalDate",e.target.value)} placeholder="مثلاً ۱۴۰۵/۰۸/۱۲" /></label>
          <label>تاریخ انتشار<input value={draft.publicationDate} onChange={e => updateDraft("publicationDate",e.target.value)} /></label>
          <label>تاریخ اجرا<input value={draft.effectiveDate} onChange={e => updateDraft("effectiveDate",e.target.value)} /></label>
          <label>نام منبع<input required value={draft.sourceName} onChange={e => updateDraft("sourceName",e.target.value)} /></label>
          <label className="span-2">نشانی منبع رسمی (HTTPS)<input required type="url" value={draft.sourceUrl} onChange={e => updateDraft("sourceUrl",e.target.value)} placeholder="https://..." /></label>
          <label className="span-2">متن کامل سند<textarea required rows="7" value={draft.bodyText} onChange={e => updateDraft("bodyText",e.target.value)} /></label>
          <label className="span-2">شرح تغییرات<input value={draft.changeSummary} onChange={e => updateDraft("changeSummary",e.target.value)} /></label>
          <div className="span-2 form-actions"><button className="primary" disabled={busy}>ثبت پیش‌نویس</button></div>
        </form>
      </section>}

      {canEdit && documents.length > 0 && <section className="panel">
        <div className="panel-title"><div><h2>ثبت نسخه اصلاحی</h2><p className="muted">برای سند موجود، متن و منبع نسخه جدید را ثبت کنید.</p></div></div>
        <form className="form-grid" onSubmit={createVersion}>
          <label className="span-2">انتخاب سند<select required value={selectedDocument} onChange={e => setSelectedDocument(e.target.value)}><option value="">انتخاب کنید…</option>{documents.map(d => <option key={d.id} value={d.id}>{d.title} — #{d.id}</option>)}</select></label>
          <label>نام منبع<input required value={versionDraft.sourceName} onChange={e => updateVersionDraft("sourceName",e.target.value)} /></label>
          <label>نشانی منبع HTTPS<input required type="url" value={versionDraft.sourceUrl} onChange={e => updateVersionDraft("sourceUrl",e.target.value)} /></label>
          <label className="span-2">متن کامل نسخه جدید<textarea required rows="6" value={versionDraft.bodyText} onChange={e => updateVersionDraft("bodyText",e.target.value)} /></label>
          <label className="span-2">شرح تغییرات<input required value={versionDraft.changeSummary} onChange={e => updateVersionDraft("changeSummary",e.target.value)} /></label>
          <div className="span-2 form-actions"><button className="primary" disabled={busy || !selectedDocument}>ثبت نسخه جدید</button></div>
        </form>
      </section>}

      <section className="panel">
        <div className="panel-title list-heading">
          <div><h2>گردش‌کار نسخه‌ها</h2><p className="muted">هر مرحله بر اساس نقش کاربری در سرور کنترل می‌شود.</p></div>
          <select value={statusFilter} onChange={e => setStatusFilter(e.target.value)}>
            <option value="ALL">همه وضعیت‌ها</option><option value="DRAFT">پیش‌نویس</option><option value="IN_REVIEW">در انتظار بازبینی</option><option value="APPROVED">تأییدشده</option><option value="REJECTED">ردشده</option><option value="PUBLISHED">منتشرشده</option><option value="ARCHIVED">بایگانی‌شده</option>
          </select>
        </div>
        <div className="version-list">
          {versions.length === 0 && <p className="empty">موردی در این وضعیت وجود ندارد.</p>}
          {versions.map(v => <article className="version-card" key={v.id}>
            <div className="version-main">
              <div><span className="version-number">نسخه {v.version_number} · شناسه {v.id}</span><h3>{v.document_title}</h3><p className="muted">{v.change_summary || "بدون شرح تغییرات"}</p></div>
              <span className={`status status-${v.review_status}`}>{labels[v.review_status] || v.review_status}</span>
            </div>
            <div className="version-meta"><span>ثبت‌کننده: {v.created_by}</span><span>منبع: {v.source_name}</span>{v.review_reason && <span>دلیل بازبینی: {v.review_reason}</span>}</div>
            {v.ocr_status && <div className="version-meta">
              <span>وضعیت OCR: {({ PENDING: "در صف پردازش", PROCESSING: "در حال استخراج متن", COMPLETED: "تکمیل‌شده", FAILED: "ناموفق", NOT_REQUIRED: "نیازی نبوده" })[v.ocr_status] || v.ocr_status}</span>
              {v.ocr_status === "FAILED" && v.ocr_error && <span>علت: {v.ocr_error}</span>}
              {v.ocr_status === "COMPLETED" && <span className="ocr-caution">متن OCR خودکار است؛ پیش از تأیید حقوقی، آن را با PDF اصلی تطبیق دهید.</span>}
              {canEdit && v.pdf_asset_id && (roles.includes("admin") || v.pdf_created_by === session?.subject) && ["PENDING","PROCESSING"].includes(v.ocr_status) && <button className="ghost" onClick={() => watchOcr(v.pdf_asset_id)}>پیگیری OCR</button>}
            </div>}
            <div className="action-row">
              <button className="ghost" onClick={() => showVersion(v.id)}>مشاهده متن نسخه</button>
              {canEdit && v.review_status === "DRAFT" && <>
                <label className="pdf-upload">بارگذاری PDF
                  <input type="file" accept="application/pdf,.pdf" disabled={busy} onChange={event => {
                    const file = event.target.files?.[0];
                    uploadPdf(v.document_id, v.id, file);
                    event.target.value = "";
                  }} />
                </label>
                <button className="primary" disabled={busy} onClick={() => submitVersion(v.id)}>ارسال برای بازبینی</button>
              </>}
              {canReview && v.review_status === "IN_REVIEW" && <>
                <input className="reason-input" placeholder="دلیل بازبینی (حداقل ۵ نویسه)" value={reviewReason} onChange={e => setReviewReason(e.target.value)} />
                <button className="primary" disabled={busy} onClick={() => reviewVersion(v.id,"APPROVED")}>تأیید</button>
                <button className="danger" disabled={busy} onClick={() => reviewVersion(v.id,"REJECTED")}>رد</button>
              </>}
              {canPublish && v.review_status === "APPROVED" && <>
                <select value={legalStatus} onChange={e => setLegalStatus(e.target.value)}><option value="VERIFIED">معتبر</option><option value="AMENDED">اصلاح‌شده</option><option value="REPEALED">منسوخ</option></select>
                <input className="date-input" placeholder="تاریخ اثرگذاری" value={effectiveFrom} onChange={e => setEffectiveFrom(e.target.value)} />
                <button className="primary" disabled={busy} onClick={() => publishVersion(v.id)}>انتشار نسخه</button>
              </>}
            </div>
          </article>)}
        </div>
      </section>

      {selectedVersion && <div className="modal-backdrop" onClick={() => setSelectedVersion(null)}>
        <section className="modal" onClick={e => e.stopPropagation()}>
          <div className="panel-title"><div><h2>{selectedVersion.version_number ? `متن نسخه ${selectedVersion.version_number}` : "متن سند"}</h2><p className="muted">{selectedVersion.source_name} · {selectedVersion.source_url}</p></div><button className="ghost" onClick={() => setSelectedVersion(null)}>بستن</button></div>
          <pre className="document-text">{selectedVersion.body_text}</pre>
        </section>
      </div>}
    </main>
    <footer>فتاح‌راه · دانش راه، قانون راه، ایمنی راه</footer>
  </div>;
}

export default App;
