package com.inventorymanager.service;

import com.inventorymanager.db.UserDAO;
import com.inventorymanager.model.User;
import org.mindrot.jbcrypt.BCrypt;

import java.util.Optional;

public class AuthService {

    private final UserDAO userDAO;
    private User currentUser;

    public AuthService(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    public User login(String username, String password) {
        User user = userDAO.findByUsername(username)
                .orElseThrow(() -> new AuthException("Invalid username or password"));

        if (!user.isActive()) {
            throw new AuthException("Account is deactivated");
        }
        if (!BCrypt.checkpw(password, user.getPasswordHash())) {
            throw new AuthException("Invalid username or password");
        }

        currentUser = user;
        return user;
    }

    public void logout() {
        currentUser = null;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public boolean isLoggedIn() {
        return currentUser != null;
    }

    public User createUser(String username, String password, User.Role role) {
        requireAdmin();
        if (userDAO.findByUsername(username).isPresent()) {
            throw new IllegalArgumentException("Username already exists: " + username);
        }
        String hash = BCrypt.hashpw(password, BCrypt.gensalt());
        User user = new User(username, hash, role);
        userDAO.insert(user);
        return user;
    }

    public User createFirstAdmin(String username, String password) {
        String hash = BCrypt.hashpw(password, BCrypt.gensalt());
        User user = new User(username, hash, User.Role.ADMIN);
        userDAO.insert(user);
        return user;
    }

    public void changePassword(int userId, String newPassword) {
        User user = userDAO.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));
        user.setPasswordHash(BCrypt.hashpw(newPassword, BCrypt.gensalt()));
        userDAO.update(user);
    }

    public void deactivateUser(int userId) {
        requireAdmin();
        userDAO.deactivate(userId);
    }

    public void setUserActive(int userId, boolean active) {
        requireAdmin();
        User user = userDAO.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));
        user.setActive(active);
        userDAO.update(user);
    }

    public java.util.List<User> getAllUsers() {
        requireAdmin();
        return userDAO.findAll();
    }

    public void updateUser(User user) {
        requireAdmin();
        userDAO.update(user);
    }

    private void requireAdmin() {
        if (currentUser == null || !currentUser.isAdmin()) {
            throw new AuthException("Admin privileges required");
        }
    }

    public Optional<User> findByUsername(String username) {
        return userDAO.findByUsername(username);
    }

    public static class AuthException extends RuntimeException {
        public AuthException(String message) {
            super(message);
        }
    }
}
