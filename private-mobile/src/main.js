import * as pdfjsLib from "pdfjs-dist";
import pdfWorker from "pdfjs-dist/build/pdf.worker.min.mjs?url";
import "./style.css";

pdfjsLib.GlobalWorkerOptions.workerSrc = pdfWorker;
const DB_NAME = "fattahrah-private";
const STORE = "documents";
const $ = id => document.getElementById(id);
let db;
let activeDoc = null;
let deferredPrompt = null;

function openDb() {
  return new Promise((resolve, reject) => {
    const request = indexedDB.open(DB_NAME, 1);
    request.onupgradeneeded = () => {
      const store = request.result.createObjectStore(STORE, { keyPath: "id" });
      store.createIndex("createdAt", "createdAt");
    };
    request.onsuccess = () => resolve(request.result);
    request.onerror = () => reject(request.error);
  });
}
function requestResult(request) {
  return new Promise((resolve, reject) => {
    request.onsuccess = () => resolve(request.result);
    request.onerror = () => reject(request.error);
  });
}
async function allDocs() {
  return requestResult(db.transaction(STORE).objectStore(STORE).getAll());
}
async function saveDoc(doc) {
  return requestResult(db.transaction(STORE, "readwrite").objectStore(STORE).put(doc));
}
async function removeDoc(id) {
  return requestResult(db.transaction(STORE, "readwrite").objectStore(STORE).delete(id));
}
function formatBytes(bytes) {
  if (bytes < 1024) return bytes + " بایت";
  if (bytes < 1048576) return (bytes / 1024).toFixed(1) + " کیلوبایت";
  return (bytes / 1048576).toFixed(1) + " مگابایت";
}
function escapeHtml(value) {
  return String(value).replace(/[&<>"']/g, char => ({ "&":"&amp;", "<":"&lt;", ">":"&gt;", '"':"&quot;", "'":"&#39;" })[char]);
}
async function extractPdf(file) {
  const bytes = new Uint8Array(await file.arrayBuffer());
  const pdf = await pdfjsLib.getDocument({ data: bytes }).promise;
  const pages = [];
  for (let pageNo = 1; pageNo <= pdf.numPages; pageNo++) {
    const page = await pdf.getPage(pageNo);
    const content = await page.getTextContent();
    pages.push(content.items.map(item => item.str || "").join(" "));
    if (pageNo % 10 === 0) {
      $("message").textContent = "در حال استخراج متن صفحه " + pageNo + " از " + pdf.numPages + "…";
    }
  }
  return { text: pages.join("\n\n"), pages: pdf.numPages };
}
async function importFiles(files) {
  const list = [...files];
  if (!list.length) return;
  $("message").textContent = "آماده‌سازی فایل‌ها…";
  for (const file of list) {
    if (file.type !== "application/pdf" && !file.name.toLowerCase().endsWith(".pdf")) continue;
    if (file.size > 50 * 1024 * 1024) {
      $("message").textContent = "فایل " + file.name + " بزرگ‌تر از سقف ۵۰ مگابایت است و اضافه نشد.";
      continue;
    }
    try {
      $("message").textContent = "در حال خواندن " + file.name + "…";
      const extracted = await extractPdf(file);
      const doc = {
        id: crypto.randomUUID(),
        name: file.name,
        title: file.name.replace(/\.pdf$/i, ""),
        text: extracted.text,
        pages: extracted.pages,
        blob: file,
        size: file.size,
        createdAt: Date.now(),
        searchable: extracted.text.trim().length > 20
      };
      await saveDoc(doc);
      if (!doc.searchable) {
        $("message").textContent = "فایل " + file.name + " ذخیره شد؛ متن قابل جست‌وجویی از آن استخراج نشد. احتمالاً PDF اسکن‌شده است و به OCR نیاز دارد.";
      }
    } catch (error) {
      $("message").textContent = "خطا در خواندن " + file.name + ": " + (error.message || "فایل نامعتبر");
    }
  }
  $("pdfFiles").value = "";
  await render();
}
async function render() {
  const docs = await allDocs();
  const term = $("search").value.trim().toLocaleLowerCase("fa");
  const filtered = docs.filter(doc => !term || (doc.title + " " + doc.text).toLocaleLowerCase("fa").includes(term));
  $("count").textContent = docs.length.toLocaleString("fa-IR");
  $("storage").textContent = formatBytes(docs.reduce((sum, doc) => sum + doc.size, 0));
  $("documents").innerHTML = filtered.map(doc => `
    <article class="doc">
      <div class="pdf-icon">PDF</div>
      <div class="doc-info"><strong>${escapeHtml(doc.title)}</strong><small>${doc.pages} صفحه · ${formatBytes(doc.size)} · ${doc.searchable ? "متن قابل جست‌وجو" : "بدون متن استخراج‌شده"}</small></div>
      <button data-open="${doc.id}" class="open">مشاهده</button>
    </article>`).join("");
  $("message").textContent = docs.length
    ? (filtered.length ? filtered.length.toLocaleString("fa-IR") + " سند نمایش داده می‌شود." : "نتیجه‌ای برای این عبارت پیدا نشد.")
    : "هنوز سندی اضافه نشده است. فایل‌های PDF را از حافظه گوشی انتخاب کنید.";
  if (navigator.storage?.estimate) {
    const estimate = await navigator.storage.estimate();
    $("storage").title = "مجموع برنامه: " + formatBytes(estimate.usage || 0) + " از " + formatBytes(estimate.quota || 0);
  }
}
async function openDoc(id) {
  const docs = await allDocs();
  activeDoc = docs.find(doc => doc.id === id);
  if (!activeDoc) return;
  $("viewerTitle").textContent = activeDoc.title;
  $("viewerText").textContent = activeDoc.text || "متن قابل استخراجی در این PDF وجود ندارد. فایل اصلی را برای مطالعه باز کنید.";
  $("openPdf").href = URL.createObjectURL(activeDoc.blob);
  $("viewer").showModal();
}
$("pdfFiles").addEventListener("change", event => importFiles(event.target.files));
$("search").addEventListener("input", render);
$("refresh").addEventListener("click", render);
$("documents").addEventListener("click", event => {
  const button = event.target.closest("[data-open]");
  if (button) openDoc(button.dataset.open);
});
$("closeViewer").addEventListener("click", () => $("viewer").close());
$("deleteDoc").addEventListener("click", async () => {
  if (!activeDoc || !confirm("این سند و فایل PDF آن از حافظه همین گوشی حذف شود؟")) return;
  await removeDoc(activeDoc.id);
  $("viewer").close();
  activeDoc = null;
  await render();
});
window.addEventListener("beforeinstallprompt", event => {
  event.preventDefault();
  deferredPrompt = event;
  $("install").hidden = false;
});
$("install").addEventListener("click", async () => {
  if (!deferredPrompt) return;
  deferredPrompt.prompt();
  await deferredPrompt.userChoice;
  deferredPrompt = null;
  $("install").hidden = true;
});
window.addEventListener("online", () => $("state").textContent = "بدون نیاز به اینترنت");
window.addEventListener("offline", () => $("state").textContent = "آفلاین");
(async () => {
  db = await openDb();
  await render();
  if ("serviceWorker" in navigator) navigator.serviceWorker.register("/sw.js").catch(() => {});
})().catch(error => $("message").textContent = "راه‌اندازی پایگاه داده محلی ناموفق بود: " + error.message);
