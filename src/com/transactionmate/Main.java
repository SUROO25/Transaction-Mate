package com.transactionmate;

import com.sun.net.httpserver.HttpServer;
import com.transactionmate.handler.AuthHandler;
import com.transactionmate.handler.StaticHandler;
import com.transactionmate.handler.TransactionHandler;
import com.transactionmate.store.DataStore;

import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

public class Main {

    public static void main(String[] args) throws Exception {
        int port = 8080;
        String envPort = System.getenv("PORT");
        if (envPort != null && envPort.matches("\\d+")) port = Integer.parseInt(envPort);
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException ignored) {
            }
        }

        // Warm up the data store (loads or seeds sample data)
        DataStore.get();

        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api/signup", new AuthHandler());
        server.createContext("/api/login", new AuthHandler());
        server.createContext("/api/google-auth", new AuthHandler());
        server.createContext("/api/me", new AuthHandler());
        server.createContext("/api/transactions", new TransactionHandler());
        server.createContext("/api/summary", new TransactionHandler());
        server.createContext("/", new StaticHandler("public"));

        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();

        System.out.println("=================================================");
        System.out.println("  TransactionMate server is running!");
        System.out.println("  Open: http://localhost:" + port);
        System.out.println("=================================================");
    }
}
