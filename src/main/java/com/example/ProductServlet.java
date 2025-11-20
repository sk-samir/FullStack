package com.example;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

@WebServlet(name = "ProductServlet", urlPatterns = {"/products", "/products/*"})
public class ProductServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private static final List<Product> products = Collections.synchronizedList(new ArrayList<>());
    private static final AtomicInteger idGenerator = new AtomicInteger(1);

    @Override
    public void init() throws ServletException {
        super.init();
        // seed with sample products if empty
        if (products.isEmpty()) {
            products.add(new Product(idGenerator.getAndIncrement(), "Widget", 9.99));
            products.add(new Product(idGenerator.getAndIncrement(), "Gadget", 14.5));
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String pathInfo = req.getPathInfo(); // might be null or "/{id}"
        resp.setContentType("application/json;charset=UTF-8");
        PrintWriter out = resp.getWriter();

        if (pathInfo == null || pathInfo.equals("/") ) {
            // return list
            out.write(serializeList(products));
            return;
        }

        // pathInfo like /{id}
        String[] parts = pathInfo.split("/");
        if (parts.length < 2) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.write("{\"error\":\"invalid path\"}");
            return;
        }
        try {
            int id = Integer.parseInt(parts[1]);
            Optional<Product> p;
            synchronized (products) {
                p = products.stream().filter(x -> x.id == id).findFirst();
            }
            if (p.isPresent()) {
                out.write(p.get().toJson());
            } else {
                resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                out.write("{\"error\":\"not found\"}");
            }
        } catch (NumberFormatException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.write("{\"error\":\"invalid id\"}");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        // create new product
        String body = readRequestBody(req);
        String name = parseStringField(body, "name");
        Double price = parseDoubleField(body, "price");
        resp.setContentType("application/json;charset=UTF-8");
        PrintWriter out = resp.getWriter();
        if (name == null || price == null) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.write("{\"error\":\"missing name or price\"}");
            return;
        }
        int id = idGenerator.getAndIncrement();
        Product p = new Product(id, name, price);
        products.add(p);
        resp.setStatus(HttpServletResponse.SC_CREATED);
        out.write(p.toJson());
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        // update product by id
        String pathInfo = req.getPathInfo();
        resp.setContentType("application/json;charset=UTF-8");
        PrintWriter out = resp.getWriter();
        if (pathInfo == null || pathInfo.equals("/")) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.write("{\"error\":\"missing id in path\"}");
            return;
        }
        String[] parts = pathInfo.split("/");
        if (parts.length < 2) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.write("{\"error\":\"invalid path\"}");
            return;
        }
        try {
            int id = Integer.parseInt(parts[1]);
            String body = readRequestBody(req);
            String name = parseStringField(body, "name");
            Double price = parseDoubleField(body, "price");
            synchronized (products) {
                Optional<Product> opt = products.stream().filter(x -> x.id == id).findFirst();
                if (opt.isPresent()) {
                    Product prod = opt.get();
                    if (name != null) prod.name = name;
                    if (price != null) prod.price = price;
                    out.write(prod.toJson());
                    return;
                }
            }
            resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
            out.write("{\"error\":\"not found\"}");
        } catch (NumberFormatException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.write("{\"error\":\"invalid id\"}");
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String pathInfo = req.getPathInfo();
        resp.setContentType("application/json;charset=UTF-8");
        PrintWriter out = resp.getWriter();
        if (pathInfo == null || pathInfo.equals("/")) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.write("{\"error\":\"missing id in path\"}");
            return;
        }
        String[] parts = pathInfo.split("/");
        if (parts.length < 2) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.write("{\"error\":\"invalid path\"}");
            return;
        }
        try {
            int id = Integer.parseInt(parts[1]);
            synchronized (products) {
                Optional<Product> opt = products.stream().filter(x -> x.id == id).findFirst();
                if (opt.isPresent()) {
                    products.remove(opt.get());
                    out.write("{\"status\":\"deleted\"}");
                    return;
                }
            }
            resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
            out.write("{\"error\":\"not found\"}");
        } catch (NumberFormatException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.write("{\"error\":\"invalid id\"}");
        }
    }

    // --- helpers ---
    private static String readRequestBody(HttpServletRequest req) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = req.getReader()) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString();
    }

    // very small/simple JSON parsing helpers (assumes flat JSON and simple values)
    private static String parseStringField(String json, String field) {
        if (json == null) return null;
        String look = '"' + field + '"' + ':';
        int idx = json.indexOf(look);
        if (idx < 0) return null;
        int start = json.indexOf('"', idx + look.length());
        if (start < 0) return null;
        int end = json.indexOf('"', start + 1);
        if (end < 0) return null;
        return json.substring(start + 1, end);
    }

    private static Double parseDoubleField(String json, String field) {
        if (json == null) return null;
        String look = '"' + field + '"' + ':';
        int idx = json.indexOf(look);
        if (idx < 0) return null;
        int start = idx + look.length();
        // skip whitespace
        while (start < json.length() && Character.isWhitespace(json.charAt(start))) start++;
        // if next char is quote, it's a string -- parse out and convert
        if (start < json.length() && json.charAt(start) == '"') {
            int s = start + 1;
            int e = json.indexOf('"', s);
            if (e < 0) return null;
            try {
                return Double.parseDouble(json.substring(s, e));
            } catch (NumberFormatException ex) {
                return null;
            }
        }
        // parse number characters
        int end = start;
        while (end < json.length() && (Character.isDigit(json.charAt(end)) || json.charAt(end) == '.' || json.charAt(end) == '-')) end++;
        if (end == start) return null;
        try {
            return Double.parseDouble(json.substring(start, end));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static String serializeList(List<Product> list) {
        StringBuilder sb = new StringBuilder();
        sb.append('[');
        boolean first = true;
        synchronized (list) {
            for (Product p : list) {
                if (!first) sb.append(',');
                sb.append(p.toJson());
                first = false;
            }
        }
        sb.append(']');
        return sb.toString();
    }

    // simple product POJO
    private static class Product {
        int id;
        String name;
        double price;

        Product(int id, String name, double price) {
            this.id = id;
            this.name = name;
            this.price = price;
        }

        String toJson() {
            // minimal escaping for quotes in name
            String safeName = name == null ? "" : name.replace("\"", "\\\"");
            return "{\"id\":" + id + ",\"name\":\"" + safeName + "\",\"price\":" + price + "}";
        }
    }
}
