requireAuth();

let allTransactions = [];

async function loadTransactions() {
  renderUserChip();
  try {
    allTransactions = await apiFetch("/api/transactions");
    applyFilters();
  } catch (err) {
    showToast(err.message);
  }
}

function applyFilters() {
  const typeFilter = document.getElementById("typeFilter").value;
  const search = document.getElementById("searchBox").value.trim().toLowerCase();

  let filtered = allTransactions;
  if (typeFilter !== "all") {
    filtered = filtered.filter((t) => t.type === typeFilter);
  }
  if (search) {
    filtered = filtered.filter(
      (t) =>
        t.category.toLowerCase().includes(search) ||
        t.source.toLowerCase().includes(search) ||
        (t.note || "").toLowerCase().includes(search)
    );
  }
  renderTable(filtered);
}

function renderTable(list) {
  const tbody = document.getElementById("txBody");
  if (list.length === 0) {
    tbody.innerHTML = '<tr><td colspan="8" class="empty-state">No transactions match this view</td></tr>';
    return;
  }
  tbody.innerHTML = list
    .map(
      (t) => `
      <tr>
        <td>${t.date}<br><span style="color:var(--muted);font-size:11.5px">${t.time}</span></td>
        <td><span class="cat-tag">${escapeHtml(t.category)}</span></td>
        <td>${escapeHtml(t.source)}</td>
        <td>${t.note ? escapeHtml(t.note) : "&mdash;"}</td>
        <td>${t.hasReceipt ? `<img src="${t.receiptImage}" class="receipt-thumb-sm" onclick="viewReceipt('${t.id}')" alt="receipt" />` : "&mdash;"}</td>
        <td><span class="pill ${t.type}">${t.type}</span></td>
        <td class="amount ${t.type}">${t.type === "credit" ? "+" : "-"} ${formatCurrency(t.amount)}</td>
        <td><button class="icon-btn" onclick="deleteTransaction('${t.id}')">Delete</button></td>
      </tr>
    `
    )
    .join("");
}

function viewReceipt(id) {
  const t = allTransactions.find((x) => x.id === id);
  if (!t || !t.receiptImage) return;
  const win = window.open("", "_blank");
  win.document.write(
    `<title>Receipt</title><body style="margin:0;background:#111;display:flex;align-items:center;justify-content:center;height:100vh;">` +
      `<img src="${t.receiptImage}" style="max-width:100%;max-height:100%;" /></body>`
  );
}

async function deleteTransaction(id) {
  if (!confirm("Remove this transaction node from your chain?")) return;
  try {
    await apiFetch("/api/transactions?id=" + encodeURIComponent(id), { method: "DELETE" });
    showToast("Transaction deleted");
    loadTransactions();
  } catch (err) {
    showToast(err.message);
  }
}

document.getElementById("typeFilter").addEventListener("change", applyFilters);
document.getElementById("searchBox").addEventListener("input", applyFilters);

loadTransactions();
