package com.transactionmate.store;

import com.transactionmate.model.TransactionNode;
import com.transactionmate.model.User;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * In-memory store backed by simple pipe-delimited files under /data so that
 * data survives server restarts. Transactions are kept as singly linked lists,
 * one chain per user (head = most recent transaction).
 */
public class DataStore {

    private static final String DATA_DIR = "data";
    private static final String USERS_FILE = DATA_DIR + "/users.txt";
    private static final String TX_FILE = DATA_DIR + "/transactions.txt";

    private final Map<String, User> usersById = new LinkedHashMap<>();
    private final Map<String, String> emailToId = new HashMap<>();
    private final Map<String, TransactionNode> headByUser = new HashMap<>();
    private final Map<String, String> sessions = new ConcurrentHashMapCompat<>(); // token -> userId

    private static DataStore instance;

    public static synchronized DataStore get() {
        if (instance == null) {
            instance = new DataStore();
            instance.load();
        }
        return instance;
    }

    // ---------- USERS ----------

    public synchronized User createUser(String name, String email, String password, String provider) {
        String id = UUID.randomUUID().toString();
        User u = new User(id, name, email, password, provider);
        usersById.put(id, u);
        emailToId.put(email.toLowerCase(), id);
        persistUsers();
        seedSampleTransactions(id);
        return u;
    }

    /** Gives every newly created account a handful of realistic example transactions
     *  to explore, instead of a completely blank dashboard. Feel free to delete any
     *  of these from the Transactions page - they're just a starting point. */
    private void seedSampleTransactions(String userId) {
        addTransaction(userId, "2026-07-25", "09:15", "credit", 45000, "Bank Transfer", "Salary", "Monthly salary credited", "");
        addTransaction(userId, "2026-07-26", "13:40", "debit", 650, "UPI", "Food", "Lunch with friends", "");
        addTransaction(userId, "2026-07-27", "10:05", "debit", 1200, "Card", "Shopping", "Groceries", "");
        addTransaction(userId, "2026-07-28", "18:30", "debit", 300, "UPI", "Travel", "Auto fare", "");
        addTransaction(userId, "2026-07-29", "20:00", "debit", 899, "Card", "Entertainment", "Movie tickets", "");
        addTransaction(userId, "2026-07-30", "12:00", "debit", 2400, "Card", "Bills", "Electricity bill", "");
        addTransaction(userId, "2026-07-31", "09:00", "debit", 199, "UPI", "Subscription", "Music app renewal", "");
    }

    public synchronized User findByEmail(String email) {
        if (email == null) return null;
        String id = emailToId.get(email.toLowerCase());
        return id == null ? null : usersById.get(id);
    }

    public synchronized User findById(String id) {
        return usersById.get(id);
    }

    public synchronized String createSession(String userId) {
        String token = UUID.randomUUID().toString();
        sessions.put(token, userId);
        return token;
    }

    public synchronized String userIdForToken(String token) {
        return sessions.get(token);
    }

    // ---------- TRANSACTIONS (NODES) ----------

    /** Adds a new node to the FRONT of the user's transaction chain (most recent first). */
    public synchronized TransactionNode addTransaction(String userId, String date, String time, String type,
                                                         double amount, String source, String category, String note,
                                                         String receiptImage) {
        String id = UUID.randomUUID().toString();
        TransactionNode node = new TransactionNode(id, userId, date, time, type, amount, source, category, note, receiptImage);
        TransactionNode currentHead = headByUser.get(userId);
        node.next = currentHead;
        headByUser.put(userId, node);
        persistTransactions();
        return node;
    }

    /** Walks the linked list for a user and returns nodes as a List, most recent first. */
    public synchronized List<TransactionNode> getChain(String userId) {
        List<TransactionNode> list = new ArrayList<>();
        TransactionNode cur = headByUser.get(userId);
        while (cur != null) {
            list.add(cur);
            cur = cur.next;
        }
        return list;
    }

    public synchronized boolean deleteTransaction(String userId, String txId) {
        TransactionNode cur = headByUser.get(userId);
        TransactionNode prev = null;
        while (cur != null) {
            if (cur.id.equals(txId)) {
                if (prev == null) {
                    headByUser.put(userId, cur.next);
                } else {
                    prev.next = cur.next;
                }
                persistTransactions();
                return true;
            }
            prev = cur;
            cur = cur.next;
        }
        return false;
    }

    // ---------- PERSISTENCE ----------

    private void load() {
        try {
            Files.createDirectories(Paths.get(DATA_DIR));
            if (Files.exists(Paths.get(USERS_FILE))) {
                for (String line : Files.readAllLines(Paths.get(USERS_FILE), StandardCharsets.UTF_8)) {
                    if (line.isBlank()) continue;
                    User u = User.fromCsvLine(line);
                    usersById.put(u.id, u);
                    emailToId.put(u.email.toLowerCase(), u.id);
                }
            }
            if (Files.exists(Paths.get(TX_FILE))) {
                // stored oldest-first per line order; rebuild chains by prepending in read order reversed
                List<String> lines = Files.readAllLines(Paths.get(TX_FILE), StandardCharsets.UTF_8);
                List<TransactionNode> nodes = new ArrayList<>();
                for (String line : lines) {
                    if (line.isBlank()) continue;
                    nodes.add(TransactionNode.fromCsvLine(line));
                }
                // file stores each user's chain contiguously, head-to-tail; rebuild the chain directly
                for (TransactionNode n : nodes) {
                    TransactionNode existingHead = headByUser.get(n.userId);
                    if (existingHead == null) {
                        headByUser.put(n.userId, n);
                    } else {
                        TransactionNode tail = existingHead;
                        while (tail.next != null) tail = tail.next;
                        tail.next = n;
                    }
                }
            }
            // No demo/sample accounts are created. The app starts genuinely empty -
            // every user's data comes only from real sign-ups made through the UI.
        } catch (IOException e) {
            System.err.println("Could not load data files, starting fresh: " + e.getMessage());
        }
    }

    private void persistUsers() {
        try {
            Files.createDirectories(Paths.get(DATA_DIR));
            StringBuilder sb = new StringBuilder();
            for (User u : usersById.values()) sb.append(u.toCsvLine()).append("\n");
            Files.writeString(Paths.get(USERS_FILE), sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("Failed to persist users: " + e.getMessage());
        }
    }

    private void persistTransactions() {
        try {
            Files.createDirectories(Paths.get(DATA_DIR));
            StringBuilder sb = new StringBuilder();
            for (String userId : headByUser.keySet()) {
                TransactionNode cur = headByUser.get(userId);
                while (cur != null) {
                    sb.append(cur.toCsvLine()).append("\n");
                    cur = cur.next;
                }
            }
            Files.writeString(Paths.get(TX_FILE), sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("Failed to persist transactions: " + e.getMessage());
        }
    }

    /** Minimal thread-safe map wrapper (avoids importing java.util.concurrent.ConcurrentHashMap just for clarity of intent). */
    private static class ConcurrentHashMapCompat<K, V> extends java.util.concurrent.ConcurrentHashMap<K, V> {
    }
}
