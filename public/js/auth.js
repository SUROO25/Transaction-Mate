// Handles login.html and signup.html form logic + Google Sign-In callback.

function showAuthError(message) {
  const box = document.getElementById("authError");
  if (!box) {
    alert(message);
    return;
  }
  box.textContent = message;
  box.classList.add("show");
}

function hideAuthError() {
  const box = document.getElementById("authError");
  if (box) box.classList.remove("show");
}

// Surface ANY uncaught script error directly on the page instead of failing silently,
// so problems are visible even without opening the browser console.
window.addEventListener("error", (event) => {
  showAuthError("Something went wrong loading the page: " + event.message);
});

async function handleLoginSubmit(event) {
  event.preventDefault();
  hideAuthError();
  const email = document.getElementById("email").value.trim();
  const password = document.getElementById("password").value;

  try {
    const data = await apiFetch("/api/login", {
      method: "POST",
      body: JSON.stringify({ email, password }),
    });
    if (!data || !data.token || !data.user) {
      showAuthError("Login succeeded but the server response was missing session data. Please try again.");
      return;
    }
    saveSession(data.token, data.user);
    window.location.href = "home.html";
  } catch (err) {
    showAuthError(err.message);
  }
}

async function handleSignupSubmit(event) {
  event.preventDefault();
  hideAuthError();
  const name = document.getElementById("name").value.trim();
  const email = document.getElementById("email").value.trim();
  const password = document.getElementById("password").value;
  const confirm = document.getElementById("confirmPassword").value;

  if (password !== confirm) {
    showAuthError("Passwords do not match");
    return;
  }
  if (password.length < 6) {
    showAuthError("Password should be at least 6 characters");
    return;
  }

  try {
    const data = await apiFetch("/api/signup", {
      method: "POST",
      body: JSON.stringify({ name, email, password }),
    });
    if (!data || !data.token || !data.user) {
      showAuthError("Account was created but the server response was missing session data. Please try logging in.");
      return;
    }
    saveSession(data.token, data.user);
    window.location.href = "home.html";
  } catch (err) {
    showAuthError(err.message);
  }
}

// Called by Google Identity Services once the user picks an account.
async function handleGoogleCredential(response) {
  hideAuthError();
  try {
    const data = await apiFetch("/api/google-auth", {
      method: "POST",
      body: JSON.stringify({ credential: response.credential }),
    });
    if (!data || !data.token || !data.user) {
      showAuthError("Google sign-in succeeded but the server response was missing session data.");
      return;
    }
    saveSession(data.token, data.user);
    window.location.href = "home.html";
  } catch (err) {
    showAuthError("Google sign-in failed: " + err.message);
  }
}

function initGoogleButton() {
  if (typeof google === "undefined" || !GOOGLE_CLIENT_ID || GOOGLE_CLIENT_ID.startsWith("YOUR_")) {
    return;
  }
  google.accounts.id.initialize({
    client_id: GOOGLE_CLIENT_ID,
    callback: handleGoogleCredential,
  });
  google.accounts.id.renderButton(document.getElementById("googleBtn"), {
    theme: "outline",
    size: "large",
    width: 320,
    text: "continue_with",
  });
}

window.addEventListener("load", () => {
  // Give the Google script a brief moment to load before trying to init.
  setTimeout(initGoogleButton, 300);
  if (getToken()) {
    window.location.href = "home.html";
  }
});
