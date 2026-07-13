package com.exam.service;

import com.exam.dao.UserDAO;
import com.exam.model.Role;
import com.exam.model.User;
import com.exam.util.PasswordHasher;
import com.exam.util.SessionManager;

public class AuthService {

    private final UserDAO userDAO = new UserDAO();

    public User login(String username, String password) {
        if (username == null || username.isBlank())
            throw new IllegalArgumentException("Username cannot be empty.");
        if (password == null || password.isBlank())
            throw new IllegalArgumentException("Password cannot be empty.");

        User user = userDAO.findByUsername(username.trim())
                .orElseThrow(() ->
                        new IllegalArgumentException("Invalid username or password."));

        boolean passwordMatches;
        if (PasswordHasher.isHashed(user.getPassword())) {
            passwordMatches = PasswordHasher.verify(password, user.getPassword());
        } else {
            passwordMatches = password.equals(user.getPassword());
            if (passwordMatches) {
                // Plain-text password verified — migrate to BCrypt immediately
                String hashed = PasswordHasher.hash(password);
                userDAO.updatePassword(user.getId(), hashed);
                user.setPassword(hashed);
            }
        }

        if (!passwordMatches)
            throw new IllegalArgumentException("Invalid username or password.");

        SessionManager.login(user);
        return user;
    }

    public void logout() {
        SessionManager.logout();
    }

    public User registerStudent(String username, String password) {
        if (username == null || username.isBlank())
            throw new IllegalArgumentException("Username cannot be empty.");
        String trimmed = username.trim();
        if (trimmed.length() > 50)
            throw new IllegalArgumentException("Username must be 50 characters or fewer.");
        if (!trimmed.matches("[a-zA-Z0-9_]+"))
            throw new IllegalArgumentException(
                    "Username may only contain letters, digits, and underscores.");
        if (password == null || password.length() < 6)
            throw new IllegalArgumentException("Password must be at least 6 characters.");
        if (password.length() > 128)
            throw new IllegalArgumentException("Password must be 128 characters or fewer.");
        if (userDAO.usernameExists(trimmed))
            throw new IllegalArgumentException(
                    "Username \"" + trimmed + "\" is already taken — please choose another.");

        String hashedPassword = PasswordHasher.hash(password);
        User user = new User(trimmed, hashedPassword, Role.STUDENT);
        int generatedId = userDAO.insert(user);
        user.setId(generatedId);
        return user;
    }
}