package com.transactionmate.handler;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.transactionmate.model.TransactionNode;
import com.transactionmate.model.User;
import com.transactionmate.store.DataStore;
import com.transactionmate.util.HttpUtil;
import com.transactionmate.util.JsonUtil;

import java.io.IOException;
import java.util.List;
import java.util.Map;

public class TransactionHandler implements HttpHandler {

    private final DataStore store = DataStore.get();

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if (HttpUtil.handlePreflight(exchange)) return;

        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod();

        User user = authenticate(exchange);
        if (user == null) {
            HttpUtil.sendError(exchange, 401, "Not authenticated. Please log in again.");
            return;
        }

        try {
            if (path.equals("/api/transactions") && method.equals("GET")) {
                handleList(exchange, user);
            } else if (path.equals("/api/transactions") && method.equals("POST")) {
                handleAdd(exchange, user);
            } else if (path.equals("/api/transactions") && method.equals("DELETE")) {
                handleDelete(exchange, user);
            } else if (path.equals("/api/summary") && method.equals("GET")) {
                handleSummary(exchange, user);
            } else {
                HttpUtil.sendError(exchange, 404, "Not found");
            }
        } catch (Exception e) {
            HttpUtil.sendError(exchange, 500, "Server error: " + e.getMessage());
        }
    }

    private User authenticate(HttpExchange exchange) {
        String token = HttpUtil.bearerToken(exchange);
        if (token == null) return null;
        String userId = store.userIdForToken(token);
        if (userId == null) return null;
        return store.findById(userId);
    }

    private void handleList(HttpExchange exchange, User user) throws IOException {
        List<TransactionNode> chain = store.getChain(user.id);
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < chain.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(chain.get(i).toJson());
        }
        sb.append("]");
        HttpUtil.sendJson(exchange, 200, sb.toString());
    }

    private void handleAdd(HttpExchange exchange, User user) throws IOException {
        Map<String, String> body = JsonUtil.parseFlatObject(HttpUtil.readBody(exchange));
        String date = body.getOrDefault("date", "").trim();
        String time = body.getOrDefault("time", "").trim();
        String type = body.getOrDefault("type", "").trim().toLowerCase();
        String amountStr = body.getOrDefault("amount", "").trim();
        String source = body.getOrDefault("source", "").trim();
        String category = body.getOrDefault("category", "").trim();
        String note = body.getOrDefault("note", "").trim();
        String receiptImage = body.getOrDefault("receiptImage", "").trim();

        if (date.isEmpty() || time.isEmpty() || amountStr.isEmpty() ||
                !(type.equals("credit") || type.equals("debit"))) {
            HttpUtil.sendError(exchange, 400, "date, time, a valid amount, and type (credit/debit) are required");
            return;
        }
        if (!date.matches("\\d{4}-\\d{2}-\\d{2}") || !time.matches("\\d{2}:\\d{2}")) {
            HttpUtil.sendError(exchange, 400, "Enter a valid date and time");
            return;
        }
        if (!receiptImage.isEmpty() && !receiptImage.matches("data:image/[a-z+.-]+;base64,[A-Za-z0-9+/=]+")) {
            HttpUtil.sendError(exchange, 400, "Receipt must be an image");
            return;
        }
        double amount;
        try {
            amount = Double.parseDouble(amountStr);
        } catch (NumberFormatException e) {
            HttpUtil.sendError(exchange, 400, "Amount must be a number");
            return;
        }
        if (!Double.isFinite(amount) || amount <= 0) {
            HttpUtil.sendError(exchange, 400, "Amount must be greater than zero");
            return;
        }
        if (source.isEmpty()) source = "Other";
        if (category.isEmpty()) category = "Uncategorized";

        TransactionNode node = store.addTransaction(user.id, date, time, type, amount, source, category, note, receiptImage);
        HttpUtil.sendJson(exchange, 201, node.toJson());
    }

    private void handleDelete(HttpExchange exchange, User user) throws IOException {
        Map<String, String> query = HttpUtil.parseQuery(exchange.getRequestURI().getRawQuery());
        String id = query.get("id");
        if (id == null || id.isBlank()) {
            HttpUtil.sendError(exchange, 400, "Missing transaction id");
            return;
        }
        boolean removed = store.deleteTransaction(user.id, id);
        if (!removed) {
            HttpUtil.sendError(exchange, 404, "Transaction not found");
            return;
        }
        HttpUtil.sendJson(exchange, 200, "{" + JsonUtil.str("status", "deleted") + "}");
    }

    private void handleSummary(HttpExchange exchange, User user) throws IOException {
        List<TransactionNode> chain = store.getChain(user.id);
        double income = 0, expense = 0;
        Map<String, Double> byCategory = new java.util.LinkedHashMap<>();
        for (TransactionNode n : chain) {
            if (n.type.equals("credit")) income += n.amount;
            else expense += n.amount;
            if (n.type.equals("debit")) {
                byCategory.merge(n.category, n.amount, Double::sum);
            }
        }
        double balance = income - expense;

        StringBuilder catJson = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, Double> e : byCategory.entrySet()) {
            if (!first) catJson.append(",");
            catJson.append(JsonUtil.raw(e.getKey(), String.valueOf(e.getValue())));
            first = false;
        }
        catJson.append("}");

        String json = "{" +
                JsonUtil.raw("income", String.valueOf(income)) + "," +
                JsonUtil.raw("expense", String.valueOf(expense)) + "," +
                JsonUtil.raw("balance", String.valueOf(balance)) + "," +
                JsonUtil.raw("count", String.valueOf(chain.size())) + "," +
                JsonUtil.raw("byCategory", catJson.toString()) +
                "}";
        HttpUtil.sendJson(exchange, 200, json);
    }
}
