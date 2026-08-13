package services;

import exceptions.AuthenticationException;
import exceptions.InvalidInputException;
import models.Admin;
import models.Buyer;
import models.Role;
import models.Seller;
import models.User;
import repositories.UserRepository;

public class AuthService {
    private UserRepository userRepo;

    public AuthService(UserRepository userRepo) {
        this.userRepo = userRepo;
    }

    // seeds a default admin so the app is usable on first run without a signup flow for admins
    public void bootstrapDefaultAdmin() {
        if (!userRepo.existsByEmail("admin@zerocap.com")) {
            String id = userRepo.nextId("USR");
            Admin a = new Admin(id, "Root Admin", "admin@zerocap.com", "admin123");
            userRepo.save(a);
        }
    }

    public User register(String name, String email, String password, Role role) throws InvalidInputException {
        if (name == null || name.trim().length() == 0) {
            throw new InvalidInputException("Name cannot be empty");
        }
        if (email == null || !email.contains("@")) {
            throw new InvalidInputException("Email looks invalid");
        }
        if (password == null || password.length() < 4) {
            throw new InvalidInputException("Password must be at least 4 characters");
        }
        if (userRepo.existsByEmail(email)) {
            throw new InvalidInputException("An account with this email already exists");
        }
        if (role == Role.ADMIN) {
            throw new InvalidInputException("Admin accounts cannot be self-registered");
        }

        String id = userRepo.nextId("USR");
        User u;
        if (role == Role.SELLER) {
            u = new Seller(id, name, email, password);
        } else {
            u = new Buyer(id, name, email, password);
        }
        userRepo.save(u);
        return u;
    }

    public User login(String email, String password) throws AuthenticationException {
        User u = userRepo.findByEmail(email);
        if (u == null) {
            throw new AuthenticationException("No account found for that email");
        }
        if (!u.checkPassword(password)) {
            throw new AuthenticationException("Incorrect password");
        }
        return u;
    }
}
