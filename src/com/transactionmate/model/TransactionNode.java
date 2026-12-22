package com.transactionmate.model;

import com.transactionmate.util.JsonUtil;

/**
 * Every transaction in TransactionMate is represented as a NODE.
 * Nodes are chained together into a singly linked list per user (most recent first),
 * which forms a clear, traceable history of financial activity - exactly like a ledger chain.
 */
public class TransactionNode {
    public String id;
    public String userId;
    public String date;        // yyyy-MM-dd
    public String time;        // HH:mm
    public String type;        // "credit" or "debit"
    public double amount;
    public String source;      // e.g. UPI, Bank Transfer, Cash, Card
    public String category;    // e.g. Food, Travel, Shopping, Salary
    public String note;
    public String receiptImage; // optional base64 data-URL of a scanned receipt photo ("" if none)
    public TransactionNode next; // pointer to the next node in this user's chain

    public TransactionNode(String id, String userId, String date, String time, String type,
                            double amount, String source, String category, String note,
                            String receiptImage) {
        this.id = id;
        this.userId = userId;
        this.date = date;
        this.time = time;
        this.type = type;
        this.amount = amount;
        this.source = source;
        this.category = category;
        this.note = note;
        this.receiptImage = receiptImage == null ? "" : receiptImage;
        this.next = null;
    }

    public String toJson() {
        return "{" +
                JsonUtil.str("id", id) + "," +
                JsonUtil.str("userId", userId) + "," +
                JsonUtil.str("date", date) + "," +
                JsonUtil.str("time", time) + "," +
                JsonUtil.str("type", type) + "," +
                JsonUtil.raw("amount", String.valueOf(amount)) + "," +
                JsonUtil.str("source", source) + "," +
                JsonUtil.str("category", category) + "," +
                JsonUtil.str("note", note == null ? "" : note) + "," +
                JsonUtil.raw("hasReceipt", String.valueOf(!receiptImage.isEmpty())) + "," +
                JsonUtil.str("receiptImage", receiptImage) +
                "}";
    }

    public String toCsvLine() {
        return id + "|" + userId + "|" + date + "|" + time + "|" + type + "|" + amount + "|" +
                esc(source) + "|" + esc(category) + "|" + esc(note) + "|" + receiptImage;
    }

    private static String esc(String s) {
        return s == null ? "" : s.replace("|", " ").replace("\n", " ").replace("\r", " ");
    }

    public static TransactionNode fromCsvLine(String line) {
        String[] p = line.split("\\|", -1);
        return new TransactionNode(p[0], p[1], p[2], p[3], p[4],
                Double.parseDouble(p[5]), p[6], p[7], p.length > 8 ? p[8] : "",
                p.length > 9 ? p[9] : "");
    }
}
