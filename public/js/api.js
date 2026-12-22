// Shared helpers used across every page of TransactionMate.

const API_BASE = ""; // same origin as the server

function getToken() {
  return localStorage.getItem("tm_token");
}

function getCachedUser() {
  const raw = localStorage.getItem("tm_user");
  return raw ? JSON.parse(raw) : null;
}

function saveSession(token, user) {
  localStorage.setItem("tm_token", token);
  localStorage.setItem("tm_user", JSON.stringify(user));
}

function clearSession() {
  localStorage.removeItem("tm_token");
  localStorage.removeItem("tm_user");
}

function logout() {
  clearSession();
  window.location.href = "login.html";
}

/** Redirects to the login page if there is no session. Call at the top of protected pages. */
function requireAuth() {
  if (!getToken()) {
    window.location.href = "login.html";
  }
}

async function apiFetch(path, options = {}) {
  const headers = options.headers ? { ...options.headers } : {};
  headers["Content-Type"] = "application/json";
  const token = getToken();
  if (token) headers["Authorization"] = "Bearer " + token;

  const res = await fetch(API_BASE + path, { ...options, headers });

  if (res.status === 401 && token) {
    clearSession();
    window.location.href = "login.html";
    throw new Error("Not authenticated");
  }

  const data = await res.json().catch(() => ({}));
  if (!res.ok) {
    throw new Error(data.error || "Something went wrong");
  }
  return data;
}

function escapeHtml(value) {
  return String(value ?? "").replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
}

function formatCurrency(amount) {
  const n = Number(amount);
  return "\u20B9" + n.toLocaleString("en-IN", { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}

function showToast(message) {
  let toast = document.getElementById("tmToast");
  if (!toast) {
    toast = document.createElement("div");
    toast.id = "tmToast";
    toast.className = "toast";
    document.body.appendChild(toast);
  }
  toast.textContent = message;
  toast.classList.add("show");
  clearTimeout(window.__tmToastTimer);
  window.__tmToastTimer = setTimeout(() => toast.classList.remove("show"), 2600);
}

/** Fills the sidebar user chip (name, email initial, logout button) on protected pages. */
function renderUserChip() {
  const user = getCachedUser();
  if (!user) return;
  const nameEl = document.getElementById("chipName");
  const emailEl = document.getElementById("chipEmail");
  const avatarEl = document.getElementById("chipAvatar");
  if (nameEl) nameEl.textContent = user.name;
  if (emailEl) emailEl.textContent = user.email;
  if (avatarEl) avatarEl.textContent = user.avatarInitial || "U";
}
