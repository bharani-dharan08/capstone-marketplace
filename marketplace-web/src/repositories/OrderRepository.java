package repositories;

import models.Order;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class OrderRepository {
    private Map<String, Order> ordersById;
    private AtomicInteger seq;

    public OrderRepository() {
        ordersById = new ConcurrentHashMap<>();
        seq = new AtomicInteger(9000);
    }

    public String nextId() {
        return "ORD-" + seq.incrementAndGet();
    }

    public void save(Order o) {
        ordersById.put(o.getOrderId(), o);
    }

    public Order findById(String orderId) {
        return ordersById.get(orderId);
    }

    public List<Order> findByBuyer(String buyerId) {
        List<Order> out = new ArrayList<>();
        for (Order o : ordersById.values()) {
            if (o.getBuyerId().equals(buyerId)) {
                out.add(o);
            }
        }
        return out;
    }

    public List<Order> findBySeller(String sellerId) {
        List<Order> out = new ArrayList<>();
        for (Order o : ordersById.values()) {
            if (o.getSellerId().equals(sellerId)) {
                out.add(o);
            }
        }
        return out;
    }

    public List<Order> findAll() {
        List<Order> out = new ArrayList<>();
        for (Order o : ordersById.values()) {
            out.add(o);
        }
        return out;
    }
}
