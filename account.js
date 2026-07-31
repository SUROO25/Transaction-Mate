requireAuth();
renderUserChip();

function loadAccount() {
  const user = getCachedUser();
  if (!user) return;
  document.getElementById("profileAvatar").textContent = user.avatarInitial;
  document.getElementById("profileName").textContent = user.name;
  document.getElementById("profileEmail").textContent = user.email;
  document.getElementById("profileProvider").textContent =
    user.provider === "google" ? "Google Sign-In" : "Email & Password";

  apiFetch("/api/summary")
    .then((summary) => {
      document.getElementById("statNodes").textContent = summary.count;
      document.getElementById("statBalance").textContent = formatCurrency(summary.balance);
    })
    .catch(() => {});
}

loadAccount();
