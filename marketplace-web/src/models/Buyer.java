package models;

import java.util.ArrayList;
import java.util.List;

public class Buyer extends User {
    private List<String> orderIds;
    private double totalSpent;

    public Buyer(String userId, String name, String email, String password) {
        super(userId, name, email, password, Role.BUYER);
        this.orderIds = new ArrayList<>();
        this.totalSpent = 0.0;
    }

    public List<String> getOrderIds() {
        return orderIds;
    }

    public void addOrderId(String orderId) {
        orderIds.add(orderId);
    }

    public double getTotalSpent() {
        return totalSpent;
    }

    public void addSpent(double amt) {
        totalSpent += amt;
    }
}
