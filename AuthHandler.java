package com.transactionmate.handler;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.transactionmate.model.User;
import com.transactionmate.store.DataStore;
import com.transactionmate.util.HttpUtil;
import com.transactionmate.util.JsonUtil;
import com.transactionmate.util.JwtUtil;

import java.io.IOException;
import java.util.Map;

public class AuthHandler implements HttpHandler {

    private final DataStore store = DataStore.get();

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if (HttpUtil.handlePreflight(exchange)) return;

        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod();

        try {
            if (path.equals("/api/signup") && method.equals("POST")) {
                handleSignup(exchange);
            } else if (path.equals("/api/login") && method.equals("POST")) {
                handleLogin(exchange);
            } else if (path.equals("/api/google-auth") && method.equals("POST")) {
                handleGoogleAuth(exchange);
            } else if (path.equals("/api/me") && method.equals("GET")) {
                handleMe(exchange);
            } else {
                HttpUtil.sendError(exchange, 404, "Not found");
            }
        } catch (Exception e) {
            HttpUtil.sendError(exchange, 500, "Server error: " + e.getMessage());
        }
    }

    private void handleSignup(HttpExchange exchange) throws IOException {
        Map<String, String> body = JsonUtil.parseFlatObject(HttpUtil.readBody(exchange));
        String name = body.getOrDefault("name", "").trim();
        String email = body.getOrDefault("email", "").trim();
        String password = body.getOrDefault("password", "");

        if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
            HttpUtil.sendError(exchange, 400, "Name, email and password are required");
            return;
        }
        if (store.findByEmail(email) != null) {
            HttpUtil.sendError(exchange, 409, "An account with this email already exists");
            return;
        }
        User user = store.createUser(name, email, password, "local");
        String token = store.createSession(user.id);
        HttpUtil.sendJson(exchange, 201, "{" + JsonUtil.str("token", token) + "," + JsonUtil.raw("user", user.toJson()) + "}");
    }

    private void handleLogin(HttpExchange exchange) throws IOException {
        Map<String, String> body = JsonUtil.parseFlatObject(HttpUtil.readBody(exchange));
        String email = body.getOrDefault("email", "").trim();
        String password = body.getOrDefault("password", "");

        User user = store.findByEmail(email);
        if (user == null || !"local".equals(user.provider) || !user.password.equals(password)) {
            HttpUtil.sendError(exchange, 401, "Invalid email or password");
            return;
        }
        String token = store.createSession(user.id);
        HttpUtil.sendJson(exchange, 200, "{" + JsonUtil.str("token", token) + "," + JsonUtil.raw("user", user.toJson()) + "}");
    }

    private void handleGoogleAuth(HttpExchange exchange) throws IOException {
        Map<String, String> body = JsonUtil.parseFlatObject(HttpUtil.readBody(exchange));
        String credential = body.get("credential");
        if (credential == null || credential.isBlank()) {
            HttpUtil.sendError(exchange, 400, "Missing Google credential token");
            return;
        }
        Map<String, String> payload;
        try {
            payload = JwtUtil.decodePayload(credential);
        } catch (Exception e) {
            HttpUtil.sendError(exchange, 400, "Invalid Google credential token");
            return;
        }
        String email = payload.getOrDefault("email", "");
        String name = payload.getOrDefault("name", email.isEmpty() ? "Google User" : email);
        if (email.isEmpty()) {
            HttpUtil.sendError(exchange, 400, "Google token did not contain an email address");
            return;
        }

        User user = store.findByEmail(email);
        if (user == null) {
            user = store.createUser(name, email, "", "google");
        }
        String token = store.createSession(user.id);
        HttpUtil.sendJson(exchange, 200, "{" + JsonUtil.str("token", token) + "," + JsonUtil.raw("user", user.toJson()) + "}");
    }

    private void handleMe(HttpExchange exchange) throws IOException {
        String token = HttpUtil.bearerToken(exchange);
        String userId = token == null ? null : store.userIdForToken(token);
        User user = userId == null ? null : store.findById(userId);
        if (user == null) {
            HttpUtil.sendError(exchange, 401, "Not authenticated");
            return;
        }
        HttpUtil.sendJson(exchange, 200, user.toJson());
    }
}
