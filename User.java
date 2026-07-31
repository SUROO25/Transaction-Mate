package com.transactionmate.model;

import com.transactionmate.util.JsonUtil;

public class User {
    public String id;
    public String name;
    public String email;
    public String password; // stored in plain text to keep the project dependency-free (no external hashing library required)
    public String provider; // "local" or "google"
    public String avatarInitial;

    public User(String id, String name, String email, String password, String provider) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.password = password;
        this.provider = provider;
        this.avatarInitial = (name != null && !name.isEmpty()) ? name.substring(0, 1).toUpperCase() : "U";
    }

    public String toJson() {
        return "{" +
                JsonUtil.str("id", id) + "," +
                JsonUtil.str("name", name) + "," +
                JsonUtil.str("email", email) + "," +
                JsonUtil.str("provider", provider) + "," +
                JsonUtil.str("avatarInitial", avatarInitial) +
                "}";
    }

    public String toCsvLine() {
        return id + "|" + esc(name) + "|" + esc(email) + "|" + esc(password) + "|" + provider;
    }

    private static String esc(String s) {
        return s == null ? "" : s.replace("|", " ");
    }

    public static User fromCsvLine(String line) {
        String[] p = line.split("\\|", -1);
        return new User(p[0], p[1], p[2], p[3], p[4]);
    }
}
