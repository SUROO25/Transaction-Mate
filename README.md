# TransactionMate

TransactionMate is a smart expense-tracking web app. Every transaction (credit or debit) is
captured as a **node** — carrying its date, time, amount, transaction ID and payment source —
and nodes are chained together (a real singly linked list, per user) into a traceable transaction
history. It has full authentication (email/password **and** Google Sign-In), a dashboard, a
transaction ledger, an "add transaction" flow, and an account page.

- **Frontend:** HTML + CSS + vanilla JavaScript
- **Backend:** Plain Java (built-in `com.sun.net.httpserver.HttpServer`) — **no Maven/Gradle,
  no external libraries required.** Just the JDK.
- **Data:** In-memory + persisted to simple files under `/data`, so your data survives restarts.
- **Auth:** Local email/password signup+login, and Google Sign-In (OAuth via Google Identity
  Services), sessions via bearer tokens.

---

## 1. Requirements

- **JDK 17 or newer** (Java 21 recommended) — https://adoptium.net
- **VS Code** with the **"Extension Pack for Java"** (Microsoft) installed
- A web browser

No Maven, no Node, no npm install — this keeps the project 100% self-contained and easy to run
straight from VS Code.

---

## 2. Run it in VS Code

1. Open the `TransactionMate` folder in VS Code (`File > Open Folder...`).
2. Let the Java extension index the project (a few seconds, look at the status bar).
3. Open `src/com/transactionmate/Main.java`.
4. Click **Run** above the `main` method (or press `F5`). VS Code will compile and start the
   embedded server automatically.
5. Open your browser at **http://localhost:8080**

You'll land on the login page. Click **"Create one"** to sign up with your own name, email, and
password — that becomes your personal account and dashboard.

### Run from a terminal instead (optional)

```bash
# from the TransactionMate/ folder
mkdir -p out
javac -d out $(find src -name "*.java")
java -cp out com.transactionmate.Main
```

Then open http://localhost:8080. To use a different port: `java -cp out com.transactionmate.Main 9090`

---

## 3. Enable Google Sign-In (optional but recommended)

Google Sign-In works out of the box in the UI, but needs a free Client ID from Google so it knows
which app is asking:

1. Go to the [Google Cloud Console credentials page](https://console.cloud.google.com/apis/credentials).
2. Create a project (or pick an existing one).
3. Click **Create Credentials → OAuth client ID → Web application**.
4. Under **Authorized JavaScript origins**, add: `http://localhost:8080`
5. Click **Create** and copy the generated **Client ID**.
6. Open `public/js/config.js` and paste it in:
   ```js
   const GOOGLE_CLIENT_ID = "PASTE-YOUR-CLIENT-ID-HERE.apps.googleusercontent.com";
   ```
7. Restart the server and reload the login page — the real "Sign in with Google" button appears.

Until you do this, the Google button area will simply show a small note telling you to configure
it — the rest of the app works fine without it.

> Note: to keep the project dependency-free, the backend decodes the Google ID token's payload
> directly (no external JWT library / network call needed to run). For a production deployment
> you would additionally verify the token signature against Google's public keys — the code has
> a comment marking exactly where to add that.

---

## 4. Project structure

```
TransactionMate/
├── src/com/transactionmate/
│   ├── Main.java                # starts the embedded HTTP server
│   ├── model/
│   │   ├── TransactionNode.java # the core "node" — id, date, time, amount, source... + next pointer
│   │   └── User.java
│   ├── store/
│   │   └── DataStore.java       # linked-list chains per user, sessions, file persistence, sample data
│   ├── handler/
│   │   ├── AuthHandler.java     # /api/signup, /api/login, /api/google-auth, /api/me
│   │   ├── TransactionHandler.java # /api/transactions (GET/POST/DELETE), /api/summary
│   │   └── StaticHandler.java   # serves the frontend
│   └── util/                    # JSON, JWT-decode, HTTP helpers (no external deps)
├── public/                      # frontend
│   ├── login.html / signup.html
│   ├── home.html                # dashboard
│   ├── transactions.html        # full ledger, search + filter + delete
│   ├── add-transaction.html     # add a new transaction node
│   ├── account.html             # profile + logout
│   ├── css/style.css
│   ├── js/ (api.js, auth.js, home.js, transactions.js, add-transaction.js, account.js, config.js)
│   └── assets/logo.svg          # original node-graph logo
└── data/                        # auto-created; users.txt & transactions.txt (persisted storage)
```

## 5. How the "node automation" works

`TransactionNode` (see `model/TransactionNode.java`) is a real linked-list node: it has a `next`
pointer. `DataStore.addTransaction()` always prepends a new node to the front of that user's
chain, so the most recent transaction is always the head — exactly like a ledger/blockchain-style
append pattern. `DataStore.getChain()` walks the list to rebuild the full ordered history. This is
the automation layer: every submitted transaction is instantly captured, classified (type,
category, source) and linked into the chain with no manual sorting required.

## 6. Sample data & receipt scanning

- Every new sign-up gets a handful of starter transactions automatically, so the dashboard and
  ledger are never empty on first login. Feel free to delete them from the Transactions page.
- On the **Add Transaction** page you can tap **Take Photo** (opens your camera on phones/tablets)
  or **Upload Image** to attach a receipt. Hit **Scan & Auto-fill** and the app runs OCR
  (via Tesseract.js, loaded from a CDN, so this needs an internet connection) on the photo and
  tries to fill in the amount, date and a note automatically — always double-check the fields
  before saving, since receipt layouts vary and OCR isn't perfect. The photo itself is stored with
  the transaction and viewable from the Transactions ledger.

## 7. API summary

| Method | Endpoint            | Description                          |
|--------|----------------------|---------------------------------------|
| POST   | `/api/signup`         | Create a local account                |
| POST   | `/api/login`           | Log in with email/password            |
| POST   | `/api/google-auth`     | Log in/sign up via Google credential  |
| GET    | `/api/me`               | Get current user (auth required)      |
| GET    | `/api/transactions`     | List the user's transaction chain     |
| POST   | `/api/transactions`     | Add a new transaction node            |
| DELETE | `/api/transactions?id=` | Remove a node from the chain          |
| GET    | `/api/summary`          | Income / expense / balance / by-category |

## 8. For your resume

This project demonstrates: REST API design, custom linked-list data structures, session-based
authentication, OAuth (Google Sign-In) integration, dependency-free backend engineering in Java,
and a responsive multi-page frontend built with HTML/CSS/JS. Example resume bullet:

> **TransactionMate — Personal Expense Tracker** (Java, HTML/CSS/JS, REST API)
> Built a full-stack expense-tracking web app that models every transaction as a linked-list node
> for traceable history; implemented secure authentication (email/password + Google OAuth),
> a REST API, and a responsive multi-page dashboard with live spending analytics.
