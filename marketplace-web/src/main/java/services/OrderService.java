package services;

import exceptions.InvalidInputException;
import exceptions.ProductNotFoundException;
import exceptions.StockDepletedException;
import exceptions.UnauthorizedAccessException;
import models.Buyer;
import models.Order;
import models.OrderStatus;
import models.Product;
import models.Seller;
import repositories.OrderRepository;
import repositories.ProductRepository;
import repositories.UserRepository;
import java.util.List;

public class OrderService {
    private OrderRepository orderRepo;
    private ProductRepository productRepo;
    private UserRepository userRepo;

    public OrderService(OrderRepository orderRepo, ProductRepository productRepo, UserRepository userRepo) {
        this.orderRepo = orderRepo;
        this.productRepo = productRepo;
        this.userRepo = userRepo;
    }

    public Order placeOrder(Buyer buyer, String productId, int qty) throws ProductNotFoundException, StockDepletedException, InvalidInputException {
        if (qty <= 0) {
            throw new InvalidInputException("Quantity must be at least 1");
        }
        Product p = productRepo.findById(productId);
        if (p == null || !p.isActive()) {
            throw new ProductNotFoundException("Product " + productId + " does not exist");
        }
        if (p.getStock() < qty) {
            throw new StockDepletedException("Only " + p.getStock() + " units left for " + p.getName());
        }

        double total = p.getPrice() * qty;
        p.reduceStock(qty);
        productRepo.save(p);

        String id = orderRepo.nextId();
        Order o = new Order(id, buyer.getUserId(), productId, p.getSellerId(), qty, total);
        o.setStatus(OrderStatus.CONFIRMED);
        orderRepo.save(o);

        buyer.addOrderId(id);
        buyer.addSpent(total);

        // credit the seller's running revenue total, look them up fresh from the repo
        Object sellerObj = userRepo.findById(p.getSellerId());
        if (sellerObj instanceof Seller) {
            ((Seller) sellerObj).addRevenue(total);
        }

        return o;
    }

    public void cancelOrder(Buyer buyer, String orderId) throws ProductNotFoundException, UnauthorizedAccessException, InvalidInputException {
        Order o = orderRepo.findById(orderId);
        if (o == null) {
            throw new ProductNotFoundException("Order " + orderId + " does not exist");
        }
        if (!o.getBuyerId().equals(buyer.getUserId())) {
            throw new UnauthorizedAccessException("This order does not belong to you");
        }
        if (o.getStatus() == OrderStatus.COMPLETED || o.getStatus() == OrderStatus.CANCELLED) {
            throw new InvalidInputException("Order already in a final state: " + o.getStatus());
        }

        // restock the units since the order never completed
        Product p = productRepo.findById(o.getProductId());
        if (p != null) {
            p.setStock(p.getStock() + o.getQuantity());
            productRepo.save(p);
        }

        o.setStatus(OrderStatus.CANCELLED);
        orderRepo.save(o);
    }

    public void markShipped(Seller seller, String orderId) throws ProductNotFoundException, UnauthorizedAccessException, InvalidInputException {
        Order o = orderRepo.findById(orderId);
        if (o == null) {
            throw new ProductNotFoundException("Order " + orderId + " does not exist");
        }
        if (!o.getSellerId().equals(seller.getUserId())) {
            throw new UnauthorizedAccessException("This order does not belong to your store");
        }
        if (o.getStatus() != OrderStatus.CONFIRMED) {
            throw new InvalidInputException("Order must be CONFIRMED before it can ship, currently " + o.getStatus());
        }
        o.setStatus(OrderStatus.SHIPPED);
        orderRepo.save(o);
    }

    public void markCompleted(Buyer buyer, String orderId) throws ProductNotFoundException, UnauthorizedAccessException, InvalidInputException {
        Order o = orderRepo.findById(orderId);
        if (o == null) {
            throw new ProductNotFoundException("Order " + orderId + " does not exist");
        }
        if (!o.getBuyerId().equals(buyer.getUserId())) {
            throw new UnauthorizedAccessException("This order does not belong to you");
        }
        if (o.getStatus() != OrderStatus.SHIPPED) {
            throw new InvalidInputException("Order must be SHIPPED before it can be marked completed, currently " + o.getStatus());
        }
        o.setStatus(OrderStatus.COMPLETED);
        orderRepo.save(o);
    }

    public List<Order> getBuyerOrders(String buyerId) {
        return orderRepo.findByBuyer(buyerId);
    }

    public List<Order> getSellerOrders(String sellerId) {
        return orderRepo.findBySeller(sellerId);
    }

    public List<Order> getAllOrders() {
        return orderRepo.findAll();
    }

    // sums total GMV across every non-cancelled order, used by the admin dashboard
    public double getTotalGMV() {
        List<Order> all = orderRepo.findAll();
        double sum = 0.0;
        for (int i = 0; i < all.size(); i++) {
            Order o = all.get(i);
            if (o.getStatus() != OrderStatus.CANCELLED) {
                sum += o.getTotalPrice();
            }
        }
        return sum;
    }
}
