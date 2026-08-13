package services;

import exceptions.InvalidInputException;
import exceptions.ProductNotFoundException;
import exceptions.UnauthorizedAccessException;
import models.Product;
import models.Seller;
import repositories.ProductRepository;
import java.util.List;

public class ProductService {
    private ProductRepository productRepo;

    public ProductService(ProductRepository productRepo) {
        this.productRepo = productRepo;
    }

    public Product createProduct(Seller seller, String name, String description, double price, int stock) throws InvalidInputException {
        if (name == null || name.trim().length() == 0) {
            throw new InvalidInputException("Product name cannot be empty");
        }
        if (price <= 0) {
            throw new InvalidInputException("Price must be greater than zero");
        }
        if (stock < 0) {
            throw new InvalidInputException("Stock cannot be negative");
        }
        String id = productRepo.nextId();
        Product p = new Product(id, seller.getUserId(), name, description, price, stock);
        productRepo.save(p);
        seller.addProductId(id);
        return p;
    }

    public void updateProduct(Seller seller, String productId, String name, String description, double price, int stock)
            throws ProductNotFoundException, UnauthorizedAccessException, InvalidInputException {
        Product p = productRepo.findById(productId);
        if (p == null) {
            throw new ProductNotFoundException("Product " + productId + " does not exist");
        }
        if (!p.getSellerId().equals(seller.getUserId())) {
            throw new UnauthorizedAccessException("You do not own this product");
        }
        if (price <= 0) {
            throw new InvalidInputException("Price must be greater than zero");
        }
        if (stock < 0) {
            throw new InvalidInputException("Stock cannot be negative");
        }
        p.setName(name);
        p.setDescription(description);
        p.setPrice(price);
        p.setStock(stock);
        productRepo.save(p);
    }

    public void deleteProduct(Seller seller, String productId) throws ProductNotFoundException, UnauthorizedAccessException {
        Product p = productRepo.findById(productId);
        if (p == null) {
            throw new ProductNotFoundException("Product " + productId + " does not exist");
        }
        if (!p.getSellerId().equals(seller.getUserId())) {
            throw new UnauthorizedAccessException("You do not own this product");
        }
        productRepo.delete(productId);
        seller.removeProductId(productId);
    }

    public Product getProduct(String productId) throws ProductNotFoundException {
        Product p = productRepo.findById(productId);
        if (p == null) {
            throw new ProductNotFoundException("Product " + productId + " does not exist");
        }
        return p;
    }

    public List<Product> getAllActive() {
        List<Product> all = productRepo.findAll();
        List<Product> out = new java.util.ArrayList<>();
        // filtering manually here instead of a stream so it's explicit which rules apply
        for (int i = 0; i < all.size(); i++) {
            Product p = all.get(i);
            if (p.isActive()) {
                out.add(p);
            }
        }
        return out;
    }

    public List<Product> getBySeller(String sellerId) {
        return productRepo.findBySeller(sellerId);
    }

    public List<Product> search(String keyword) {
        return productRepo.searchByName(keyword);
    }
}
