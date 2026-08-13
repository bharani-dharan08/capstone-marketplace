package web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import exceptions.*;
import models.*;
import repositories.*;
import services.*;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class WebServer {
    private static final UserRepository userRepo = new UserRepository();
    private static final ProductRepository productRepo = new ProductRepository();
    private static final OrderRepository orderRepo = new OrderRepository();
    private static final AuthService authService = new AuthService(userRepo);
    private static final ProductService productService = new ProductService(productRepo);
    private static final OrderService orderService = new OrderService(orderRepo, productRepo, userRepo);

    public static void main(String[] args) throws Exception {
        authService.bootstrapDefaultAdmin();

        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/", WebServer::handleRoot);
        server.createContext("/api/login", WebServer::handleLogin);
        server.createContext("/api/register", WebServer::handleRegister);
        server.createContext("/api/products", WebServer::handleProducts);
        server.createContext("/api/seller/products", WebServer::handleSellerProducts);
        server.createContext("/api/place-order", WebServer::handlePlaceOrder);
        server.createContext("/api/my-orders", WebServer::handleMyOrders);
        server.createContext("/api/admin/overview", WebServer::handleAdminOverview);
        server.setExecutor(null);
        server.start();

        System.out.println("ZeroCap web app running at http://localhost:8080");
    }

    private static void handleRoot(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendText(exchange, 405, "Method not allowed");
            return;
        }

        String html = """
            <!DOCTYPE html>
            <html lang="en">
            <head>
              <meta charset="UTF-8" />
              <meta name="viewport" content="width=device-width, initial-scale=1.0" />
              <title>ZeroCap Marketplace</title>
              <style>
                * { box-sizing: border-box; }
                body { margin: 0; font-family: Arial, sans-serif; background: #f5f7fb; color: #1f2937; }
                .container { max-width: 1200px; margin: 0 auto; padding: 24px; }
                .topbar { display: flex; justify-content: space-between; align-items: center; background: #111827; color: white; padding: 18px 24px; border-radius: 12px; margin-bottom: 24px; }
                .brand { font-size: 1.8rem; font-weight: bold; }
                .status { font-size: 0.95rem; color: #d1fae5; }
                .grid { display: grid; grid-template-columns: 1fr 1.4fr; gap: 24px; }
                .panel { background: white; border-radius: 12px; padding: 20px; box-shadow: 0 4px 12px rgba(0,0,0,0.06); }
                h2 { margin-top: 0; }
                form { display: flex; flex-direction: column; gap: 12px; }
                input, select, button { padding: 10px 12px; font-size: 1rem; border-radius: 8px; border: 1px solid #d1d5db; }
                button { background: #2563eb; color: white; border: none; cursor: pointer; font-weight: bold; }
                button.secondary { background: #4b5563; }
                .hidden { display: none; }
                .muted { color: #6b7280; }
                .product-list, .order-list, .user-list { list-style: none; padding: 0; margin: 0; }
                .product-list li, .order-list li, .user-list li { border: 1px solid #e5e7eb; border-radius: 10px; padding: 12px; margin-bottom: 10px; background: #fafafa; }
              </style>
            </head>
            <body>
              <div class="container">
                <div class="topbar">
                  <div class="brand">ZeroCap</div>
                  <div id="sessionStatus" class="status">Not logged in</div>
                </div>
                <div class="grid">
                  <div>
                    <div class="panel">
                      <h2>Login</h2>
                      <form id="loginForm">
                        <input type="email" id="loginEmail" placeholder="Email" required />
                        <input type="password" id="loginPassword" placeholder="Password" required />
                        <button type="submit">Login</button>
                      </form>
                      <p class="muted">Default admin: admin@zerocap.com / admin123</p>
                    </div>
                    <div class="panel" style="margin-top: 20px;">
                      <h2>Register</h2>
                      <form id="registerForm">
                        <input type="text" id="registerName" placeholder="Name" required />
                        <input type="email" id="registerEmail" placeholder="Email" required />
                        <input type="password" id="registerPassword" placeholder="Password" required />
                        <select id="registerRole">
                          <option value="SELLER">Seller</option>
                          <option value="BUYER">Buyer</option>
                        </select>
                        <button type="submit">Register</button>
                      </form>
                    </div>
                  </div>
                  <div>
                    <div class="panel">
                      <div style="display:flex; justify-content:space-between; align-items:center;">
                        <h2 style="margin-bottom:0;">Marketplace</h2>
                        <button id="logoutBtn" class="secondary hidden">Logout</button>
                      </div>
                      <div id="message" class="muted">Browse products below.</div>
                      <ul id="productList" class="product-list" style="margin-top: 16px;"></ul>
                    </div>
                    <div id="sellerPanel" class="panel hidden" style="margin-top: 20px;">
                      <h2>Add Product</h2>
                      <form id="productForm">
                        <input type="text" id="productName" placeholder="Product name" required />
                        <input type="text" id="productDescription" placeholder="Description" required />
                        <input type="number" id="productPrice" placeholder="Price" min="0.01" step="0.01" required />
                        <input type="number" id="productStock" placeholder="Stock" min="0" required />
                        <button type="submit">Create Product</button>
                      </form>
                      <h3 style="margin-top: 20px;">My products</h3>
                      <ul id="sellerProducts" class="product-list"></ul>
                      <h3 style="margin-top: 20px;">Store orders</h3>
                      <ul id="sellerOrders" class="order-list"></ul>
                    </div>
                    <div id="buyerPanel" class="panel hidden" style="margin-top: 20px;">
                      <h2>Place an order</h2>
                      <form id="orderForm">
                        <input type="text" id="orderProductId" placeholder="Product ID" required />
                        <input type="number" id="orderQty" placeholder="Quantity" min="1" required />
                        <button type="submit">Buy now</button>
                      </form>
                      <h3 style="margin-top: 20px;">My orders</h3>
                      <ul id="buyerOrders" class="order-list"></ul>
                    </div>
                    <div id="adminPanel" class="panel hidden" style="margin-top: 20px;">
                      <h2>Admin overview</h2>
                      <div id="adminOverview"></div>
                    </div>
                  </div>
                </div>
              </div>
              <script>
                const state = { user: null };
                function setMessage(text, isError = false) {
                  const box = document.getElementById('message');
                  box.textContent = text;
                  box.style.color = isError ? '#b91c1c' : '#6b7280';
                }
                async function request(path, options = {}) {
                  const res = await fetch(path, { headers: { 'Content-Type': 'application/json' }, ...options });
                  const text = await res.text();
                  let data = null;
                  try { data = text ? JSON.parse(text) : null; } catch (e) { data = { message: text }; }
                  if (!res.ok) throw new Error(data.message || 'Request failed');
                  return data;
                }
                function renderSession() {
                  const status = document.getElementById('sessionStatus');
                  const logoutBtn = document.getElementById('logoutBtn');
                  const sellerPanel = document.getElementById('sellerPanel');
                  const buyerPanel = document.getElementById('buyerPanel');
                  const adminPanel = document.getElementById('adminPanel');
                  if (state.user) {
                    status.textContent = 'Logged in as ' + state.user.name + ' (' + state.user.role + ')';
                    logoutBtn.classList.remove('hidden');
                  } else {
                    status.textContent = 'Not logged in';
                    logoutBtn.classList.add('hidden');
                  }
                  sellerPanel.classList.toggle('hidden', !(state.user && state.user.role === 'SELLER'));
                  buyerPanel.classList.toggle('hidden', !(state.user && state.user.role === 'BUYER'));
                  adminPanel.classList.toggle('hidden', !(state.user && state.user.role === 'ADMIN'));
                }
                function renderProducts(items) {
                  const list = document.getElementById('productList');
                  if (!items || !items.length) {
                    list.innerHTML = '<li>No products available right now.</li>';
                    return;
                  }
                  list.innerHTML = items.map(p => `
                    <li>
                      <strong>${p.name}</strong> - $${p.price}<br/>
                      <span class="muted">${p.description}</span><br/>
                      Stock: ${p.stock} | ID: ${p.productId} | Seller: ${p.sellerId}
                    </li>
                  `).join('');
                }
                function renderOrders(list, targetId) {
                  const root = document.getElementById(targetId);
                  if (!list || !list.length) {
                    root.innerHTML = '<li>No orders found.</li>';
                    return;
                  }
                  root.innerHTML = list.map(o => `
                    <li>
                      <strong>${o.orderId}</strong> - ${o.status}<br/>
                      Product: ${o.productId} | Qty: ${o.quantity} | Total: $${o.totalPrice}
                    </li>
                  `).join('');
                }
                function renderAdmin(data) {
                  const target = document.getElementById('adminOverview');
                  if (!data) {
                    target.innerHTML = '<p>No overview available.</p>';
                    return;
                  }
                  target.innerHTML = `
                    <p><strong>Total GMV:</strong> $${data.gmv}</p>
                    <h3>Users</h3>
                    <ul class="user-list">${(data.users || []).map(u => `<li>${u.name} - ${u.role} (${u.email})</li>`).join('')}</ul>
                    <h3>Products</h3>
                    <ul class="product-list">${(data.products || []).map(p => `<li>${p.name} - $${p.price} - stock ${p.stock}</li>`).join('')}</ul>
                    <h3>Orders</h3>
                    <ul class="order-list">${(data.orders || []).map(o => `<li>${o.orderId} - ${o.status} - $${o.totalPrice}</li>`).join('')}</ul>
                  `;
                }
                async function loadProducts() {
                  const data = await request('/api/products');
                  renderProducts(data.products || []);
                }
                async function loadMyOrders() {
                  if (!state.user) return;
                  const data = await request('/api/my-orders?userId=' + encodeURIComponent(state.user.userId));
                  renderOrders(data.orders || [], 'buyerOrders');
                  renderOrders(data.sellerOrders || [], 'sellerOrders');
                }
                async function loadAdminOverview() {
                  if (!state.user || state.user.role !== 'ADMIN') return;
                  const data = await request('/api/admin/overview');
                  renderAdmin(data);
                }
                document.getElementById('loginForm').addEventListener('submit', async function (e) {
                  e.preventDefault();
                  try {
                    const payload = { email: document.getElementById('loginEmail').value, password: document.getElementById('loginPassword').value };
                    const data = await request('/api/login', { method: 'POST', body: JSON.stringify(payload) });
                    state.user = data.user;
                    setMessage('Login successful.');
                    renderSession();
                    await loadProducts();
                    await loadMyOrders();
                    await loadAdminOverview();
                  } catch (err) {
                    setMessage(err.message, true);
                  }
                });
                document.getElementById('registerForm').addEventListener('submit', async function (e) {
                  e.preventDefault();
                  try {
                    const payload = { name: document.getElementById('registerName').value, email: document.getElementById('registerEmail').value, password: document.getElementById('registerPassword').value, role: document.getElementById('registerRole').value };
                    const data = await request('/api/register', { method: 'POST', body: JSON.stringify(payload) });
                    state.user = data.user;
                    setMessage('Registration successful.');
                    renderSession();
                    await loadProducts();
                    await loadMyOrders();
                  } catch (err) {
                    setMessage(err.message, true);
                  }
                });
                document.getElementById('productForm').addEventListener('submit', async function (e) {
                  e.preventDefault();
                  if (!state.user || state.user.role !== 'SELLER') return;
                  try {
                    const payload = { sellerId: state.user.userId, name: document.getElementById('productName').value, description: document.getElementById('productDescription').value, price: Number(document.getElementById('productPrice').value), stock: Number(document.getElementById('productStock').value) };
                    await request('/api/seller/products', { method: 'POST', body: JSON.stringify(payload) });
                    document.getElementById('productForm').reset();
                    setMessage('Product created successfully.');
                    await loadProducts();
                    await loadMyOrders();
                  } catch (err) {
                    setMessage(err.message, true);
                  }
                });
                document.getElementById('orderForm').addEventListener('submit', async function (e) {
                  e.preventDefault();
                  if (!state.user || state.user.role !== 'BUYER') return;
                  try {
                    const payload = { buyerId: state.user.userId, productId: document.getElementById('orderProductId').value, quantity: Number(document.getElementById('orderQty').value) };
                    await request('/api/place-order', { method: 'POST', body: JSON.stringify(payload) });
                    document.getElementById('orderForm').reset();
                    setMessage('Order placed successfully.');
                    await loadProducts();
                    await loadMyOrders();
                  } catch (err) {
                    setMessage(err.message, true);
                  }
                });
                document.getElementById('logoutBtn').addEventListener('click', function () {
                  state.user = null;
                  renderSession();
                  setMessage('Logged out.');
                  loadProducts();
                });
                renderSession();
                loadProducts();
              </script>
            </body>
            </html>
            """;
        sendHtml(exchange, 200, html);
    }

    private static void handleLogin(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendText(exchange, 405, "Method not allowed");
            return;
        }
        try {
            Map<String, String> form = parseJsonBody(exchange);
            User user = authService.login(form.getOrDefault("email", ""), form.getOrDefault("password", ""));
            sendJson(exchange, 200, "{\"user\":" + userToJson(user) + "}");
        } catch (Exception ex) {
            sendJson(exchange, 401, "{\"message\":\"" + jsonEscape(ex.getMessage()) + "\"}");
        }
    }

    private static void handleRegister(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendText(exchange, 405, "Method not allowed");
            return;
        }
        try {
            Map<String, String> form = parseJsonBody(exchange);
            Role role = Role.valueOf(form.getOrDefault("role", "BUYER").toUpperCase());
            User user = authService.register(form.getOrDefault("name", ""), form.getOrDefault("email", ""), form.getOrDefault("password", ""), role);
            sendJson(exchange, 200, "{\"user\":" + userToJson(user) + "}");
        } catch (Exception ex) {
            sendJson(exchange, 400, "{\"message\":\"" + jsonEscape(ex.getMessage()) + "\"}");
        }
    }

    private static void handleProducts(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendText(exchange, 405, "Method not allowed");
            return;
        }
        List<Product> all = productService.getAllActive();
        StringBuilder sb = new StringBuilder();
        sb.append("{\"products\":[");
        for (int i = 0; i < all.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(productToJson(all.get(i)));
        }
        sb.append("]}");
        sendJson(exchange, 200, sb.toString());
    }

    private static void handleSellerProducts(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendText(exchange, 405, "Method not allowed");
            return;
        }
        try {
            Map<String, String> form = parseJsonBody(exchange);
            Seller seller = (Seller) userRepo.findById(form.getOrDefault("sellerId", ""));
            if (seller == null) throw new InvalidInputException("Seller not found");
            Product p = productService.createProduct(seller, form.getOrDefault("name", ""), form.getOrDefault("description", ""), Double.parseDouble(form.getOrDefault("price", "0")), Integer.parseInt(form.getOrDefault("stock", "0")));
            sendJson(exchange, 200, "{\"product\":" + productToJson(p) + ",\"message\":\"Product created\"}");
        } catch (Exception ex) {
            sendJson(exchange, 400, "{\"message\":\"" + jsonEscape(ex.getMessage()) + "\"}");
        }
    }

    private static void handlePlaceOrder(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendText(exchange, 405, "Method not allowed");
            return;
        }
        try {
            Map<String, String> form = parseJsonBody(exchange);
            Buyer buyer = (Buyer) userRepo.findById(form.getOrDefault("buyerId", ""));
            if (buyer == null) throw new InvalidInputException("Buyer not found");
            Order order = orderService.placeOrder(buyer, form.getOrDefault("productId", ""), Integer.parseInt(form.getOrDefault("quantity", "1")));
            sendJson(exchange, 200, "{\"order\":" + orderToJson(order) + ",\"message\":\"Order created\"}");
        } catch (Exception ex) {
            sendJson(exchange, 400, "{\"message\":\"" + jsonEscape(ex.getMessage()) + "\"}");
        }
    }

    private static void handleMyOrders(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendText(exchange, 405, "Method not allowed");
            return;
        }
        String query = exchange.getRequestURI().getRawQuery();
        String userId = query != null ? readQueryParam(query, "userId") : "";
        User user = userRepo.findById(userId);
        if (user == null) {
            sendJson(exchange, 400, "{\"message\":\"User not found\"}");
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("{\"orders\":[");
        if (user.getRole() == Role.BUYER) {
            List<Order> orders = orderService.getBuyerOrders(userId);
            for (int i = 0; i < orders.size(); i++) {
                if (i > 0) sb.append(',');
                sb.append(orderToJson(orders.get(i)));
            }
        }
        sb.append("],\"sellerOrders\":[");
        if (user.getRole() == Role.SELLER) {
            List<Order> sellerOrders = orderService.getSellerOrders(userId);
            for (int i = 0; i < sellerOrders.size(); i++) {
                if (i > 0) sb.append(',');
                sb.append(orderToJson(sellerOrders.get(i)));
            }
        }
        sb.append("]}");
        sendJson(exchange, 200, sb.toString());
    }

    private static void handleAdminOverview(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendText(exchange, 405, "Method not allowed");
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("{\"gmv\":\"").append(String.format("%.2f", orderService.getTotalGMV())).append("\",\"users\":[");
        List<User> users = new ArrayList<>(userRepo.findAll());
        for (int i = 0; i < users.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(userToJson(users.get(i)));
        }
        sb.append("],\"products\":[");
        List<Product> products = productService.getAllActive();
        for (int i = 0; i < products.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(productToJson(products.get(i)));
        }
        sb.append("],\"orders\":[");
        List<Order> orders = orderService.getAllOrders();
        for (int i = 0; i < orders.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(orderToJson(orders.get(i)));
        }
        sb.append("]}");
        sendJson(exchange, 200, sb.toString());
    }

    private static Map<String, String> parseJsonBody(HttpExchange exchange) throws IOException {
        String body = readBody(exchange);
        Map<String, String> result = new HashMap<>();
        Pattern pattern = Pattern.compile("\\\"([^\\\"]+)\\\"\\s*:\\s*(\\\"((?:\\\\.|[^\\\\\"])*?)\\\"|\\d+(?:\\.\\d+)?)");
        Matcher matcher = pattern.matcher(body);
        while (matcher.find()) {
            String key = matcher.group(1);
            String value = matcher.group(2);
            if (value.startsWith("\"")) {
                value = value.substring(1, value.length() - 1);
                value = value.replace("\\\\", "\\").replace("\\\"", "\"");
            }
            result.put(key, value);
        }
        return result;
    }

    private static String readBody(HttpExchange exchange) throws IOException {
        InputStream in = exchange.getRequestBody();
        byte[] bytes = in.readAllBytes();
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static String userToJson(User user) {
        return "{\"userId\":\"" + jsonEscape(user.getUserId()) + "\",\"name\":\"" + jsonEscape(user.getName()) + "\",\"email\":\"" + jsonEscape(user.getEmail()) + "\",\"role\":\"" + user.getRole() + "\"}";
    }

    private static String productToJson(Product product) {
        return "{\"productId\":\"" + jsonEscape(product.getProductId()) + "\",\"sellerId\":\"" + jsonEscape(product.getSellerId()) + "\",\"name\":\"" + jsonEscape(product.getName()) + "\",\"description\":\"" + jsonEscape(product.getDescription()) + "\",\"price\":" + product.getPrice() + ",\"stock\":" + product.getStock() + "}";
    }

    private static String orderToJson(Order order) {
        return "{\"orderId\":\"" + jsonEscape(order.getOrderId()) + "\",\"buyerId\":\"" + jsonEscape(order.getBuyerId()) + "\",\"productId\":\"" + jsonEscape(order.getProductId()) + "\",\"sellerId\":\"" + jsonEscape(order.getSellerId()) + "\",\"quantity\":" + order.getQuantity() + ",\"totalPrice\":" + order.getTotalPrice() + ",\"status\":\"" + order.getStatus() + "\"}";
    }

    private static String jsonEscape(String input) {
        if (input == null) return "";
        return input.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) { os.write(bytes); }
    }

    private static void sendText(HttpExchange exchange, int status, String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) { os.write(bytes); }
    }

    private static void sendHtml(HttpExchange exchange, int status, String html) throws IOException {
        byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) { os.write(bytes); }
    }

    private static String readQueryParam(String query, String key) {
        for (String pair : query.split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2 && key.equals(kv[0])) {
                return URLDecoder.decode(kv[1], StandardCharsets.UTF_8);
            }
        }
        return "";
    }
}
