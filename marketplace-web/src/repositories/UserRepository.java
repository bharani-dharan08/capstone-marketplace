package repositories;

import models.User;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

// simple in-memory store keyed by userId, uses ConcurrentHashMap so it's safe if
// we ever wire in multiple sessions hitting it at once
public class UserRepository {
    private Map<String, User> usersById;
    private Map<String, String> emailToId;
    private AtomicInteger seq;

    public UserRepository() {
        usersById = new ConcurrentHashMap<>();
        emailToId = new ConcurrentHashMap<>();
        seq = new AtomicInteger(1000);
    }

    public String nextId(String prefix) {
        return prefix + "-" + seq.incrementAndGet();
    }

    public void save(User u) {
        usersById.put(u.getUserId(), u);
        emailToId.put(u.getEmail().toLowerCase(), u.getUserId());
    }

    public User findById(String userId) {
        return usersById.get(userId);
    }

    public User findByEmail(String email) {
        String id = emailToId.get(email.toLowerCase());
        if (id == null) {
            return null;
        }
        return usersById.get(id);
    }

    public boolean existsByEmail(String email) {
        return emailToId.containsKey(email.toLowerCase());
    }

    public Collection<User> findAll() {
        return usersById.values();
    }
}
