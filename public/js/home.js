requireAuth();

async function loadDashboard() {
  renderUserChip();
  try {
    const [summary, transactions] = await Promise.all([
      apiFetch("/api/summary"),
      apiFetch("/api/transactions"),
    ]);

    document.getElementById("incomeValue").textContent = formatCurrency(summary.income);
    document.getElementById("expenseValue").textContent = formatCurrency(summary.expense);
    document.getElementById("balanceValue").textContent = formatCurrency(summary.balance);
    document.getElementById("countValue").textContent = summary.count + " nodes tracked";

    renderCategoryBars(summary.byCategory);
    renderRecentTransactions(transactions.slice(0, 6));
  } catch (err) {
    showToast(err.message);
  }
}

function renderCategoryBars(byCategory) {
  const container = document.getElementById("categoryBars");
  const entries = Object.entries(byCategory).sort((a, b) => b[1] - a[1]);
  if (entries.length === 0) {
    container.innerHTML = '<div class="empty-state">No spending yet. Add your first transaction!</div>';
    return;
  }
  const max = Math.max(...entries.map((e) => e[1]));
  container.innerHTML = entries
    .map(([cat, amt]) => `
      <div class="bar-row">
        <div class="bar-label">${escapeHtml(cat)}</div>
        <div class="bar-track"><div class="bar-fill" style="width:${(amt / max) * 100}%"></div></div>
        <div class="bar-value">${formatCurrency(amt)}</div>
      </div>
    `)
    .join("");
}

function renderRecentTransactions(list) {
  const tbody = document.getElementById("recentBody");
  if (list.length === 0) {
    tbody.innerHTML = '<tr><td colspan="5" class="empty-state">No transactions yet</td></tr>';
    return;
  }
  tbody.innerHTML = list
    .map(
      (t) => `
      <tr>
        <td>${t.date}<br><span style="color:var(--muted);font-size:11.5px">${t.time}</span></td>
        <td><span class="cat-tag">${escapeHtml(t.category)}</span></td>
        <td>${escapeHtml(t.source)}</td>
        <td><span class="pill ${t.type}">${t.type}</span></td>
        <td class="amount ${t.type}">${t.type === "credit" ? "+" : "-"} ${formatCurrency(t.amount)}</td>
      </tr>
    `
    )
    .join("");
}

loadDashboard();
