//  Main.java
//  This is the ENTRY POINT of the app — the first file
//  Java runs when you type: java Main
//
//  It does two things:
//    1. Creates an HTTP server on port 8080
//    2. Sets up URL routes (like signposts) for the browser

import com.sun.net.httpserver.*;   // Java's built-in HTTP server
import java.io.*;
import java.net.*;
import java.nio.file.*;

public class Main {

    public static void main(String[] args) throws Exception {

        //  Step 1: Create the HabitManager (loads data.json)
        HabitManager manager = new HabitManager();

        //  Step 2: Start an HTTP server on port 8080
        //  InetSocketAddress(8080) = "listen on port 8080"
        //  The second argument (0) = use default backlog
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);

        //  Route 1: /api/ — handles all API requests
        //  This path matches: /api/habits, /api/habits/add, etc.
        server.createContext("/api/", exchange -> {

            // Add headers so the browser accepts our response
            Headers headers = exchange.getResponseHeaders();
            headers.set("Content-Type",                 "application/json");
            headers.set("Access-Control-Allow-Origin",  "*");
            headers.set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
            headers.set("Access-Control-Allow-Headers", "Content-Type");

            // Handle "preflight" OPTIONS requests from the browser
            if (exchange.getRequestMethod().equals("OPTIONS")) {
                exchange.sendResponseHeaders(204, -1); // 204 = No Content
                return;
            }

            // Read the URL path and HTTP method
            String path   = exchange.getRequestURI().getPath();  // e.g. "/api/habits/add"
            String method = exchange.getRequestMethod();          // "GET" or "POST"
            String responseJson = "";

            try {
                // ---- Route matching ----
                if (method.equals("GET") && path.equals("/api/habits")) {
                    // Browser wants the full list of habits
                    responseJson = manager.getAllHabitsJson();

                } else if (method.equals("POST") && path.equals("/api/habits/add")) {
                    // Browser sent a new habit name
                    String body  = new String(exchange.getRequestBody().readAllBytes());
                    responseJson = manager.addHabit(body);

                } else if (method.equals("POST") && path.equals("/api/habits/complete")) {
                    // Browser sent an ID to mark as complete
                    String body  = new String(exchange.getRequestBody().readAllBytes());
                    responseJson = manager.completeHabit(body);

                } else if (method.equals("POST") && path.equals("/api/habits/delete")) {
                    // Browser sent an ID to delete
                    String body  = new String(exchange.getRequestBody().readAllBytes());
                    responseJson = manager.deleteHabit(body);

                } else {
                    responseJson = "{\"error\": \"Unknown route: " + path + "\"}";
                }

            } catch (Exception e) {
                responseJson = "{\"error\": \"Server error: " + e.getMessage() + "\"}";
                System.out.println("  [ERROR] " + e.getMessage());
            }

            // Send the JSON response back to the browser
            byte[] bytes = responseJson.getBytes("UTF-8");
            exchange.sendResponseHeaders(200, bytes.length);
            OutputStream out = exchange.getResponseBody();
            out.write(bytes);
            out.close();
        });

        //  Route 2: / — serves the index.html page
        //  This is the "fallback" that catches everything else
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();

            // Only serve the HTML file for "/" or "/index.html"
            if (path.equals("/") || path.equals("/index.html")) {
                try {
                    byte[] html = Files.readAllBytes(Paths.get("index.html"));
                    exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
                    exchange.sendResponseHeaders(200, html.length);
                    exchange.getResponseBody().write(html);
                    exchange.getResponseBody().close();
                } catch (IOException e) {
                    // index.html not found
                    String error = "<h1>Error: index.html not found! Make sure it is in the same folder.</h1>";
                    byte[] bytes = error.getBytes();
                    exchange.getResponseHeaders().set("Content-Type", "text/html");
                    exchange.sendResponseHeaders(404, bytes.length);
                    exchange.getResponseBody().write(bytes);
                    exchange.getResponseBody().close();
                }
            } else {
                // Any other path gets a 404
                exchange.sendResponseHeaders(404, 0);
                exchange.getResponseBody().close();
            }
        });

        //  Step 3: Start the server!
        server.start();

        // Print a nice startup message in the terminal
        System.out.println();
        System.out.println("  +========================================+");
        System.out.println("  |     Gamified Habit Tracker is LIVE!    |");
        System.out.println("  +========================================+");
        System.out.println("  |                                        |");
        System.out.println("  |   Open:  http://localhost:8080         |");
        System.out.println("  |   Stop:  Press Ctrl + C                |");
        System.out.println("  |                                        |");
        System.out.println("  +========================================+");
        System.out.println();
    }
}
