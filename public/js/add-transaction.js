requireAuth();
renderUserChip();

function prefillNow() {
  const now = new Date();
  // local date, not UTC
  const dateStr = new Date(now.getTime() - now.getTimezoneOffset() * 60000).toISOString().slice(0, 10);
  const timeStr = now.toTimeString().slice(0, 5);
  document.getElementById("date").value = dateStr;
  document.getElementById("time").value = timeStr;
}
prefillNow();

// ---------- Receipt capture ----------

let receiptDataUrl = "";

function handleReceiptFile(file) {
  if (!file) return;
  const reader = new FileReader();
  reader.onload = () => {
    const image = new Image();
    image.onload = () => {
      // shrink large phone photos so the upload stays small
      const scale = Math.min(1, 1600 / Math.max(image.width, image.height));
      const canvas = document.createElement("canvas");
      canvas.width = Math.round(image.width * scale);
      canvas.height = Math.round(image.height * scale);
      canvas.getContext("2d").drawImage(image, 0, 0, canvas.width, canvas.height);
      showReceipt(canvas.toDataURL("image/jpeg", 0.8));
    };
    image.onerror = () => showToast("That file is not a readable image");
    image.src = reader.result;
  };
  reader.readAsDataURL(file);
}

function showReceipt(dataUrl) {
    receiptDataUrl = dataUrl;
    document.getElementById("receiptPreview").src = receiptDataUrl;
    document.getElementById("receiptEmpty").style.display = "none";
    document.getElementById("receiptPreviewWrap").style.display = "block";
    document.getElementById("scanStatus").textContent = "Ready to scan.";
}

document.getElementById("receiptCamera").addEventListener("change", (e) => handleReceiptFile(e.target.files[0]));
document.getElementById("receiptUpload").addEventListener("change", (e) => handleReceiptFile(e.target.files[0]));

function removeReceipt() {
  receiptDataUrl = "";
  document.getElementById("receiptCamera").value = "";
  document.getElementById("receiptUpload").value = "";
  document.getElementById("receiptPreview").src = "";
  document.getElementById("receiptEmpty").style.display = "block";
  document.getElementById("receiptPreviewWrap").style.display = "none";
}

// Very lightweight heuristics to pull an amount / date / merchant out of raw OCR text.
// Receipts vary a lot, so this is a best-effort auto-fill - always double check before saving.
function extractFromReceiptText(text) {
  const result = {};

  const lines = text.split("\n").map((l) => l.trim()).filter(Boolean);
  const moneyPattern = /(?:\u20B9|rs\.?|inr)?\s?([0-9]{1,3}(?:[,0-9]{0,10})(?:\.[0-9]{1,2})?)/i;
  let bestAmount = null;

  const totalLine = lines.find((l) => /total|amount due|grand total|net pay/i.test(l));
  if (totalLine) {
    const m = totalLine.match(moneyPattern);
    if (m) bestAmount = parseFloat(m[1].replace(/,/g, ""));
  }
  if (bestAmount === null) {
    let max = 0;
    for (const l of lines) {
      const m = l.match(moneyPattern);
      if (m) {
        const val = parseFloat(m[1].replace(/,/g, ""));
        if (!isNaN(val) && val > max) max = val;
      }
    }
    if (max > 0) bestAmount = max;
  }
  if (bestAmount !== null) result.amount = bestAmount;

  const dateMatch = text.match(/\b(\d{1,2}[\/\-.]\d{1,2}[\/\-.]\d{2,4}|\d{4}-\d{2}-\d{2})\b/);
  if (dateMatch) {
    const raw = dateMatch[1];
    let parsed = null;
    if (/^\d{4}-\d{2}-\d{2}$/.test(raw)) {
      parsed = raw;
    } else {
      const parts = raw.split(/[\/\-.]/);
      if (parts.length === 3) {
        let d = parts[0], mo = parts[1], y = parts[2];
        if (y.length === 2) y = "20" + y;
        if (parseInt(d, 10) > 12) {
          parsed = y + "-" + mo.padStart(2, "0") + "-" + d.padStart(2, "0");
        } else {
          parsed = y + "-" + d.padStart(2, "0") + "-" + mo.padStart(2, "0");
        }
      }
    }
    if (parsed) result.date = parsed;
  }

  if (lines.length > 0) result.note = lines[0].slice(0, 60);

  return result;
}

async function scanReceipt() {
  if (!receiptDataUrl) return;
  const statusEl = document.getElementById("scanStatus");
  const scanBtn = document.getElementById("scanBtn");
  scanBtn.disabled = true;
  statusEl.textContent = "Reading the receipt... this can take a few seconds.";

  try {
    if (typeof Tesseract === "undefined") {
      statusEl.textContent = "Scanner library didn't load (needs an internet connection). You can still fill the form manually.";
      return;
    }
    const result = await Tesseract.recognize(receiptDataUrl, "eng");
    const text = (result && result.data && result.data.text) ? result.data.text : "";
    const extracted = extractFromReceiptText(text);

    if (extracted.amount) document.getElementById("amount").value = extracted.amount;
    if (extracted.date) document.getElementById("date").value = extracted.date;
    if (extracted.note) document.getElementById("note").value = extracted.note;

    if (extracted.amount || extracted.date) {
      statusEl.textContent = "Auto-filled from the receipt - please double-check the fields below.";
      showToast("Receipt scanned \u2713 review the auto-filled fields");
    } else {
      statusEl.textContent = "Couldn't confidently read the amount/date - please fill them in manually.";
    }
  } catch (err) {
    statusEl.textContent = "Couldn't scan this image. You can still fill the form manually.";
  } finally {
    scanBtn.disabled = false;
  }
}

// ---------- Form submit ----------

async function handleAddTransaction(event) {
  event.preventDefault();
  const box = document.getElementById("formError");
  box.classList.remove("show");

  const payload = {
    date: document.getElementById("date").value,
    time: document.getElementById("time").value,
    type: document.getElementById("type").value,
    amount: document.getElementById("amount").value,
    source: document.getElementById("source").value,
    category: document.getElementById("category").value,
    note: document.getElementById("note").value,
    receiptImage: receiptDataUrl,
  };

  try {
    await apiFetch("/api/transactions", {
      method: "POST",
      body: JSON.stringify(payload),
    });
    showToast("Transaction node added to your chain \u2713");
    document.getElementById("txForm").reset();
    removeReceipt();
    prefillNow();
    setTimeout(() => (window.location.href = "transactions.html"), 700);
  } catch (err) {
    box.textContent = err.message;
    box.classList.add("show");
  }
}
