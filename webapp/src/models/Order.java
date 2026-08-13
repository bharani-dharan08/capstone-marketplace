package models;

public class Order {
    private String orderId;
    private String buyerId;
    private String productId;
    private String sellerId;
    private int quantity;
    private double totalPrice;
    private OrderStatus status;
    private long createdAt;

    public Order(String orderId, String buyerId, String productId, String sellerId, int quantity, double totalPrice) {
        this.orderId = orderId;
        this.buyerId = buyerId;
        this.productId = productId;
        this.sellerId = sellerId;
        this.quantity = quantity;
        this.totalPrice = totalPrice;
        this.status = OrderStatus.PENDING;
        this.createdAt = System.currentTimeMillis();
    }

    public String getOrderId() {
        return orderId;
    }

    public String getBuyerId() {
        return buyerId;
    }

    public String getProductId() {
        return productId;
    }

    public String getSellerId() {
        return sellerId;
    }

    public int getQuantity() {
        return quantity;
    }

    public double getTotalPrice() {
        return totalPrice;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    @Override
    public String toString() {
        return orderId + " | product=" + productId + " | qty=" + quantity + " | $" + totalPrice + " | " + status;
    }
}
