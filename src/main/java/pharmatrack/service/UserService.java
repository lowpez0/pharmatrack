package pharmatrack.service;

import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import pharmatrack.entity.User;
import pharmatrack.entity.enums.AccountStatus;
import pharmatrack.repository.UserRepository;
import pharmatrack.entity.enums.UserRole;

import java.util.List;

@Service
@Transactional
public class UserService {

    private static final int MIN_PASSWORD_LENGTH = 8;

    private final UserRepository userRepo;
    private final PasswordEncoder passwordEncoder;

    @Autowired
    public UserService(UserRepository userRepo, PasswordEncoder passwordEncoder) {
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
    }

    public User createUser(User user) {
        // authenticate() trims the username, so store it trimmed as well
        String username = user.getUsername() == null ? "" : user.getUsername().trim();
        String fullName = user.getFullName() == null ? "" : user.getFullName().trim();
        String password = user.getPassword();

        validateNames(fullName, username);
        if (password == null || password.isBlank() || password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException(
                    "Password must be at least " + MIN_PASSWORD_LENGTH + " characters.");
        }
        if (user.getRole() == null) {
            throw new IllegalArgumentException("Please select a role.");
        }
        if (userRepo.existsByUsername(username)) {
            throw new IllegalArgumentException("Username already exists.");
        }

        user.setUsername(username);
        user.setFullName(fullName);
        user.setPassword(passwordEncoder.encode(password));
        user.setAccountStatus(AccountStatus.ACTIVE);

        return userRepo.save(user);
    }

    public List<User> getAllUsers() {
        return userRepo.findAll();
    }

    public User getUserById(int userId) {

        return userRepo.findById(userId)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "User not found with ID: " + userId
                        ));
    }

    public User getUserByUsername(String username) {

        return userRepo.findByUsername(username)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "User not found with username: " + username
                        ));
    }

    public User updateUser(int userId, User updatedUser) {
        User existingUser = getUserById(userId);

        if (!existingUser.getUsername().equals(updatedUser.getUsername())
                && userRepo.existsByUsername(updatedUser.getUsername())) {

            throw new IllegalArgumentException("Username already exists.");
        }

        existingUser.setUsername(updatedUser.getUsername());
        existingUser.setFullName(updatedUser.getFullName());
        existingUser.setRole(updatedUser.getRole());

        return userRepo.save(existingUser);
    }

    public User deactivateUser(int userId) {
        User user = getUserById(userId);
        user.setAccountStatus(AccountStatus.INACTIVE);

        return userRepo.save(user);
    }

    public User activateUser(int userId) {
        User user = getUserById(userId);
        user.setAccountStatus(AccountStatus.ACTIVE);

        return userRepo.save(user);
    }

    public void changePassword(int userId, String newPassword) {
        User user = getUserById(userId);
        if (newPassword == null || newPassword.isBlank()) {
            throw new IllegalArgumentException("Password cannot be empty.");
        }

        user.setPassword(passwordEncoder.encode(newPassword));

        userRepo.save(user);
    }

    // Used by the profile page: only the full name and username can change here
    public User updateOwnProfile(int userId, String fullName, String username) {
        User user = getUserById(userId);
        String newFullName = fullName == null ? "" : fullName.trim();
        String newUsername = username == null ? "" : username.trim();

        validateNames(newFullName, newUsername);

        // Another account with this username blocks it; your own (e.g. changing letter case) doesn't
        boolean taken = userRepo.findByUsername(newUsername)
                .filter(other -> other.getUserId() != userId)
                .isPresent();
        if (taken) {
            throw new IllegalArgumentException("Username already exists.");
        }

        user.setFullName(newFullName);
        user.setUsername(newUsername);

        return userRepo.save(user);
    }

    private void validateNames(String fullName, String username) {
        if (fullName.isEmpty() || fullName.length() > 100) {
            throw new IllegalArgumentException("Full name is required (up to 100 characters).");
        }
        if (username.isEmpty() || username.length() > 50) {
            throw new IllegalArgumentException("Username is required (up to 50 characters).");
        }
    }

    public void changeOwnPassword(int userId, String currentPassword,
                                  String newPassword, String retypedPassword) {
        User user = getUserById(userId);

        if (currentPassword == null || !passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new IllegalArgumentException("Current password is incorrect.");
        }
        if (newPassword == null || newPassword.isBlank() || newPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException(
                    "New password must be at least " + MIN_PASSWORD_LENGTH + " characters.");
        }
        if (!newPassword.equals(retypedPassword)) {
            throw new IllegalArgumentException("New passwords do not match.");
        }

        changePassword(userId, newPassword);
    }

    public User authenticate(String username, String rawPassword, UserRole selectedRole) {
        final String invalid = "Invalid username or password.";

        if (username == null || username.isBlank() || rawPassword == null || rawPassword.isEmpty()) {
            throw new IllegalArgumentException(invalid);
        }
        if (selectedRole == null) {
            throw new IllegalArgumentException("Please select a role.");
        }

        User user = userRepo.findByUsername(username.trim())
                .orElseThrow(() -> new IllegalArgumentException(invalid));

        if (!passwordEncoder.matches(rawPassword, user.getPassword())) {
            throw new IllegalArgumentException(invalid);
        }
        // These two only show after the password is correct, so they don't reveal which usernames exist
        if (user.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new IllegalArgumentException("This account is inactive. Please contact an administrator.");
        }
        if (user.getRole() != selectedRole) {
            throw new IllegalArgumentException("The selected role doesn't match this account.");
        }

        return user;
    }
}