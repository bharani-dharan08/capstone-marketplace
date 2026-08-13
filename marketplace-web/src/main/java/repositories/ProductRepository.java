package repositories;

import models.Product;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class ProductRepository {
    private Map<String, Product> productsById;
    private AtomicInteger seq;

    public ProductRepository() {
        productsById = new ConcurrentHashMap<>();
        seq = new AtomicInteger(5000);
    }

    public String nextId() {
        return "PRD-" + seq.incrementAndGet();
    }

    public void save(Product p) {
        productsById.put(p.getProductId(), p);
    }

    public Product findById(String productId) {
        return productsById.get(productId);
    }

    public void delete(String productId) {
        productsById.remove(productId);
    }

    public List<Product> findAll() {
        List<Product> out = new ArrayList<>();
        for (Product p : productsById.values()) {
            out.add(p);
        }
        return out;
    }

    // basic linear search, kept as an explicit loop instead of streams per project spec
    public List<Product> findBySeller(String sellerId) {
        List<Product> out = new ArrayList<>();
        for (Product p : productsById.values()) {
            if (p.getSellerId().equals(sellerId)) {
                out.add(p);
            }
        }
        return out;
    }

    public List<Product> searchByName(String keyword) {
        List<Product> out = new ArrayList<>();
        String kw = keyword.toLowerCase();
        for (Product p : productsById.values()) {
            if (p.isActive() && p.getName().toLowerCase().contains(kw)) {
                out.add(p);
            }
        }
        return out;
    }
}
