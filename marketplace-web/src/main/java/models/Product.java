package models;

public class Product {
    private String productId;
    private String sellerId;
    private String name;
    private String description;
    private double price;
    private int stock;
    private boolean active;

    public Product(String productId, String sellerId, String name, String description, double price, int stock) {
        this.productId = productId;
        this.sellerId = sellerId;
        this.name = name;
        this.description = description;
        this.price = price;
        this.stock = stock;
        this.active = true;
    }

    public String getProductId() {
        return productId;
    }

    public String getSellerId() {
        return sellerId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public int getStock() {
        return stock;
    }

    public void setStock(int stock) {
        this.stock = stock;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    // pulls units off the shelf when an order gets placed, caller must check availability first
    public void reduceStock(int qty) {
        this.stock -= qty;
    }

    @Override
    public String toString() {
        String status = active ? "ACTIVE" : "DISABLED";
        return productId + " | " + name + " | $" + price + " | stock=" + stock + " | " + status;
    }
}
