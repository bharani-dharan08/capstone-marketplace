package models;

// base class for every account in the system, holds the stuff every role needs
public class User {
    protected String userId;
    protected String name;
    protected String email;
    protected String password;
    protected Role role;

    public User(String userId, String name, String email, String password, Role role) {
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.password = password;
        this.role = role;
    }

    public String getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }

    public Role getRole() {
        return role;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    // used at login time, kept simple since we're not hashing in this in-memory version
    public boolean checkPassword(String attempt) {
        return this.password != null && this.password.equals(attempt);
    }

    @Override
    public String toString() {
        return "[" + role + "] " + name + " (" + email + ")";
    }
}
