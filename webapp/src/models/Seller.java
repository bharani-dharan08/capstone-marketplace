package models;

import java.util.ArrayList;
import java.util.List;

public class Seller extends User {
    private List<String> productIds;
    private double totalRevenue;

    public Seller(String userId, String name, String email, String password) {
        super(userId, name, email, password, Role.SELLER);
        this.productIds = new ArrayList<>();
        this.totalRevenue = 0.0;
    }

    public List<String> getProductIds() {
        return productIds;
    }

    public void addProductId(String productId) {
        productIds.add(productId);
    }

    public void removeProductId(String productId) {
        productIds.remove(productId);
    }

    public double getTotalRevenue() {
        return totalRevenue;
    }

    public void addRevenue(double amt) {
        totalRevenue += amt;
    }
}
