package ui;

import exceptions.AuthenticationException;
import exceptions.InvalidInputException;
import exceptions.ProductNotFoundException;
import exceptions.StockDepletedException;
import exceptions.UnauthorizedAccessException;
import models.Admin;
import models.Buyer;
import models.Order;
import models.Product;
import models.Role;
import models.Seller;
import models.User;
import repositories.OrderRepository;
import repositories.ProductRepository;
import repositories.UserRepository;
import services.AuthService;
import services.OrderService;
import services.ProductService;

import java.util.List;
import java.util.Scanner;

// this is the single entry point that routes menu choices based on the active session's role
public class ConsoleUI {
    private Scanner sc;
    private AuthService authService;
    private ProductService productService;
    private OrderService orderService;
    private UserRepository userRepo;

    private User currentUser;
    private boolean running;

    public ConsoleUI() {
        sc = new Scanner(System.in);
        userRepo = new UserRepository();
        ProductRepository productRepo = new ProductRepository();
        OrderRepository orderRepo = new OrderRepository();

        authService = new AuthService(userRepo);
        productService = new ProductService(productRepo);
        orderService = new OrderService(orderRepo, productRepo, userRepo);

        authService.bootstrapDefaultAdmin();
        running = true;
    }

    public void start() {
        System.out.println("=== Welcome to the Capstone Marketplace ===");
        System.out.println("(default admin login -> admin@zerocap.com / admin123)");

        while (running) {
            if (currentUser == null) {
                showGuestMenu();
            } else if (currentUser.getRole() == Role.ADMIN) {
                showAdminMenu();
            } else if (currentUser.getRole() == Role.SELLER) {
                showSellerMenu();
            } else {
                showBuyerMenu();
            }
        }

        System.out.println("Goodbye.");
        sc.close();
    }

    // ---------- guest ----------

    private void showGuestMenu() {
        System.out.println("\n--- Guest Menu ---");
        System.out.println("1. Login");
        System.out.println("2. Register as Seller");
        System.out.println("3. Register as Buyer");
        System.out.println("4. Exit");
        int choice = readInt("Choose: ");

        switch (choice) {
            case 1:
                doLogin();
                break;
            case 2:
                doRegister(Role.SELLER);
                break;
            case 3:
                doRegister(Role.BUYER);
                break;
            case 4:
                running = false;
                break;
            default:
                System.out.println("Invalid option, try again.");
        }
    }

    private void doLogin() {
        String email = readLine("Email: ");
        String password = readLine("Password: ");
        try {
            currentUser = authService.login(email, password);
            System.out.println("Logged in as " + currentUser);
        } catch (AuthenticationException e) {
            System.out.println("Login failed: " + e.getMessage());
        }
    }

    private void doRegister(Role role) {
        String name = readLine("Name: ");
        String email = readLine("Email: ");
        String password = readLine("Password (min 4 chars): ");
        try {
            User u = authService.register(name, email, password, role);
            System.out.println("Registered successfully: " + u);
        } catch (InvalidInputException e) {
            System.out.println("Registration failed: " + e.getMessage());
        }
    }

    // ---------- seller ----------

    private void showSellerMenu() {
        Seller seller = (Seller) currentUser;
        System.out.println("\n--- Seller Dashboard (" + seller.getName() + ") ---");
        System.out.println("Revenue so far: $" + seller.getTotalRevenue());
        System.out.println("1. Add Product");
        System.out.println("2. Update Product");
        System.out.println("3. Delete Product");
        System.out.println("4. View My Products");
        System.out.println("5. View Orders For My Store");
        System.out.println("6. Mark Order Shipped");
        System.out.println("7. Logout");
        int choice = readInt("Choose: ");

        try {
            switch (choice) {
                case 1:
                    sellerAddProduct(seller);
                    break;
                case 2:
                    sellerUpdateProduct(seller);
                    break;
                case 3:
                    sellerDeleteProduct(seller);
                    break;
                case 4:
                    sellerViewProducts(seller);
                    break;
                case 5:
                    sellerViewOrders(seller);
                    break;
                case 6:
                    sellerShipOrder(seller);
                    break;
                case 7:
                    currentUser = null;
                    break;
                default:
                    System.out.println("Invalid option, try again.");
            }
        } catch (InvalidInputException | ProductNotFoundException | UnauthorizedAccessException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private void sellerAddProduct(Seller seller) throws InvalidInputException {
        String name = readLine("Product name: ");
        String desc = readLine("Description: ");
        double price = readDouble("Price: ");
        int stock = readInt("Stock quantity: ");
        Product p = productService.createProduct(seller, name, desc, price, stock);
        System.out.println("Created " + p);
    }

    private void sellerUpdateProduct(Seller seller) throws ProductNotFoundException, UnauthorizedAccessException, InvalidInputException {
        String pid = readLine("Product ID to update: ");
        String name = readLine("New name: ");
        String desc = readLine("New description: ");
        double price = readDouble("New price: ");
        int stock = readInt("New stock: ");
        productService.updateProduct(seller, pid, name, desc, price, stock);
        System.out.println("Updated.");
    }

    private void sellerDeleteProduct(Seller seller) throws ProductNotFoundException, UnauthorizedAccessException {
        String pid = readLine("Product ID to delete: ");
        productService.deleteProduct(seller, pid);
        System.out.println("Deleted.");
    }

    private void sellerViewProducts(Seller seller) {
        List<Product> pList = productService.getBySeller(seller.getUserId());
        if (pList.size() == 0) {
            System.out.println("You have no products listed yet.");
            return;
        }
        for (int i = 0; i < pList.size(); i++) {
            System.out.println(pList.get(i));
        }
    }

    private void sellerViewOrders(Seller seller) {
        List<Order> oList = orderService.getSellerOrders(seller.getUserId());
        if (oList.size() == 0) {
            System.out.println("No orders yet for your store.");
            return;
        }
        for (int i = 0; i < oList.size(); i++) {
            System.out.println(oList.get(i));
        }
    }

    private void sellerShipOrder(Seller seller) throws ProductNotFoundException, UnauthorizedAccessException, InvalidInputException {
        String oid = readLine("Order ID to mark shipped: ");
        orderService.markShipped(seller, oid);
        System.out.println("Order marked SHIPPED.");
    }

    // ---------- buyer ----------

    private void showBuyerMenu() {
        Buyer buyer = (Buyer) currentUser;
        System.out.println("\n--- Buyer Dashboard (" + buyer.getName() + ") ---");
        System.out.println("Total spent: $" + buyer.getTotalSpent());
        System.out.println("1. Browse All Products");
        System.out.println("2. Search Products");
        System.out.println("3. Place Order");
        System.out.println("4. View My Orders");
        System.out.println("5. Cancel Order");
        System.out.println("6. Confirm Order Received");
        System.out.println("7. Logout");
        int choice = readInt("Choose: ");

        try {
            switch (choice) {
                case 1:
                    buyerBrowse();
                    break;
                case 2:
                    buyerSearch();
                    break;
                case 3:
                    buyerPlaceOrder(buyer);
                    break;
                case 4:
                    buyerViewOrders(buyer);
                    break;
                case 5:
                    buyerCancelOrder(buyer);
                    break;
                case 6:
                    buyerConfirmOrder(buyer);
                    break;
                case 7:
                    currentUser = null;
                    break;
                default:
                    System.out.println("Invalid option, try again.");
            }
        } catch (InvalidInputException | ProductNotFoundException | UnauthorizedAccessException | StockDepletedException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private void buyerBrowse() {
        List<Product> pList = productService.getAllActive();
        if (pList.size() == 0) {
            System.out.println("No products available right now.");
            return;
        }
        for (int i = 0; i < pList.size(); i++) {
            System.out.println(pList.get(i));
        }
    }

    private void buyerSearch() {
        String kw = readLine("Search keyword: ");
        List<Product> pList = productService.search(kw);
        if (pList.size() == 0) {
            System.out.println("No matches found.");
            return;
        }
        for (int i = 0; i < pList.size(); i++) {
            System.out.println(pList.get(i));
        }
    }

    private void buyerPlaceOrder(Buyer buyer) throws ProductNotFoundException, StockDepletedException, InvalidInputException {
        String pid = readLine("Product ID: ");
        int qty = readInt("Quantity: ");
        Order o = orderService.placeOrder(buyer, pid, qty);
        System.out.println("Order placed: " + o);
    }

    private void buyerViewOrders(Buyer buyer) {
        List<Order> oList = orderService.getBuyerOrders(buyer.getUserId());
        if (oList.size() == 0) {
            System.out.println("You have not placed any orders yet.");
            return;
        }
        for (int i = 0; i < oList.size(); i++) {
            System.out.println(oList.get(i));
        }
    }

    private void buyerCancelOrder(Buyer buyer) throws ProductNotFoundException, UnauthorizedAccessException, InvalidInputException {
        String oid = readLine("Order ID to cancel: ");
        orderService.cancelOrder(buyer, oid);
        System.out.println("Order cancelled and stock restored.");
    }

    private void buyerConfirmOrder(Buyer buyer) throws ProductNotFoundException, UnauthorizedAccessException, InvalidInputException {
        String oid = readLine("Order ID to confirm as received: ");
        orderService.markCompleted(buyer, oid);
        System.out.println("Order marked COMPLETED. Thanks for your purchase!");
    }

    // ---------- admin ----------

    private void showAdminMenu() {
        Admin admin = (Admin) currentUser;
        System.out.println("\n--- Admin Dashboard (" + admin.getName() + ") ---");
        System.out.println("1. View All Users");
        System.out.println("2. View All Products");
        System.out.println("3. View All Orders");
        System.out.println("4. View Platform GMV");
        System.out.println("5. Logout");
        int choice = readInt("Choose: ");

        switch (choice) {
            case 1:
                adminViewUsers();
                break;
            case 2:
                adminViewProducts();
                break;
            case 3:
                adminViewOrders();
                break;
            case 4:
                System.out.println("Total platform GMV: $" + orderService.getTotalGMV());
                break;
            case 5:
                currentUser = null;
                break;
            default:
                System.out.println("Invalid option, try again.");
        }
    }

    private void adminViewUsers() {
        for (User u : userRepo.findAll()) {
            System.out.println(u);
        }
    }

    private void adminViewProducts() {
        List<Product> pList = productService.getAllActive();
        for (int i = 0; i < pList.size(); i++) {
            System.out.println(pList.get(i));
        }
    }

    private void adminViewOrders() {
        List<Order> oList = orderService.getAllOrders();
        for (int i = 0; i < oList.size(); i++) {
            System.out.println(oList.get(i));
        }
    }

    // ---------- input helpers, kept defensive so bad input never crashes the loop ----------

    private String readLine(String prompt) {
        System.out.print(prompt);
        return sc.nextLine().trim();
    }

    private int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = sc.nextLine().trim();
            try {
                return Integer.parseInt(line);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a whole number.");
            }
        }
    }

    private double readDouble(String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = sc.nextLine().trim();
            try {
                return Double.parseDouble(line);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number.");
            }
        }
    }
}
