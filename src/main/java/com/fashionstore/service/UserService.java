package com.fashionstore.service;

import com.fashionstore.config.AppConfig;
import com.fashionstore.dao.UserDAO;
import com.fashionstore.dao.UserTokenDAO;
import com.fashionstore.exception.ConflictException;
import com.fashionstore.exception.UnauthorizedException;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.model.User;
import com.fashionstore.model.UserToken;
import com.fashionstore.util.PasswordUtil;
import com.fashionstore.util.RateLimiter;
import com.fashionstore.util.ValidationUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.Optional;

/**
 * Security-hardened user authentication, registration, password reset, and email verification service.
 */
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);
    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int LOCKOUT_MINUTES = 15;
    private static final int EMAIL_VERIFY_HOURS = 24;
    private static final int PASSWORD_RESET_MINUTES = 30;

    private final UserDAO userDAO;
    private final UserTokenDAO userTokenDAO;
    private final EmailService emailService;
    private final RateLimiter authRateLimiter;

    public UserService(UserDAO userDAO, UserTokenDAO userTokenDAO, EmailService emailService) {
        this.userDAO = Objects.requireNonNull(userDAO, "userDAO must not be null");
        this.userTokenDAO = Objects.requireNonNull(userTokenDAO, "userTokenDAO must not be null");
        this.emailService = Objects.requireNonNull(emailService, "emailService must not be null");
        this.authRateLimiter = new RateLimiter(10, 1.0 / 6.0);
    }

    public boolean register(User user) {
        if (user == null) {
            throw new ValidationException("User details are required");
        }
        String name = ValidationUtil.requireName(user.getName(), "Full name");
        String email = ValidationUtil.requireEmail(user.getEmail());
        ValidationUtil.requireStrongPassword(user.getPassword());
        String phone = ValidationUtil.requirePhone(user.getPhone());
        String address = ValidationUtil.requireAddress(user.getAddress());

        if (userDAO.emailExists(email)) {
            throw new ConflictException("An account with this email already exists");
        }

        user.setName(name);
        user.setEmail(email);
        user.setPassword(PasswordUtil.hash(user.getPassword()));
        user.setPhone(phone);
        user.setAddress(address);
        user.setRole("CUSTOMER");
        user.setEmailVerified(false);
        user.setEnabled(true);
        user.setPasswordNeedsRehash(false);

        boolean created = userDAO.registerUser(user);
        if (created) {
            log.info("Registered user userId={} email={}", user.getUserId(), email);
            issueEmailVerificationToken(user);
        }
        return created;
    }

    public User login(String email, String password) {
        return login(email, password, "unknown");
    }

    public User login(String email, String password, String clientIp) {
        String normalizedEmail = ValidationUtil.trimToNull(email);
        if (normalizedEmail == null || password == null || password.isEmpty()) {
            return null;
        }
        normalizedEmail = normalizedEmail.toLowerCase();

        String rateKey = (clientIp != null ? clientIp : "unknown") + ":" + normalizedEmail;
        if (!authRateLimiter.tryConsume(rateKey) || !authRateLimiter.tryConsume("ip:" + clientIp)) {
            throw new UnauthorizedException("Too many authentication attempts. Please wait a moment and try again.");
        }

        User user = userDAO.getUserByEmail(normalizedEmail);
        if (user == null) {
            // Execute dummy BCrypt check to minimize timing discrepancy for unknown emails
            PasswordUtil.verify(password, "$2a$12$7EqJtq98hPqEX7fNZaFWoO5r5vH6L9pS8F3eQ8wY6X3r6U8c2N5mG");
            return null;
        }

        if (!user.isEnabled()) {
            throw new UnauthorizedException("Your account has been disabled. Please contact support.");
        }

        Timestamp now = Timestamp.from(Instant.now());
        if (user.getLockedUntil() != null && user.getLockedUntil().after(now)) {
            throw new UnauthorizedException("Account is temporarily locked due to repeated failed login attempts.");
        }

        boolean authenticated = false;
        if (PasswordUtil.isBcryptHash(user.getPassword())) {
            authenticated = PasswordUtil.verify(password, user.getPassword());
        } else if (user.isPasswordNeedsRehash()) {
            // Transparent legacy plaintext password migration on first successful login only
            authenticated = PasswordUtil.constantTimeEquals(password, user.getPassword());
            if (authenticated) {
                String upgradedHash = PasswordUtil.hash(password);
                userDAO.upgradePasswordHash(user.getUserId(), upgradedHash);
                user.setPassword(upgradedHash);
                user.setPasswordNeedsRehash(false);
                log.info("Upgraded legacy password to BCrypt cost={} for userId={}", PasswordUtil.BCRYPT_COST, user.getUserId());
            }
        }

        if (!authenticated) {
            int nextAttempts = user.getFailedLoginAttempts() + 1;
            Timestamp lockedUntil = nextAttempts >= MAX_FAILED_ATTEMPTS
                    ? Timestamp.from(Instant.now().plus(LOCKOUT_MINUTES, ChronoUnit.MINUTES))
                    : null;
            userDAO.recordFailedLogin(user.getUserId(), nextAttempts, lockedUntil);
            log.warn("Failed login attempt #{} for userId={}", nextAttempts, user.getUserId());
            return null;
        }

        if (user.getFailedLoginAttempts() > 0 || user.getLockedUntil() != null) {
            userDAO.resetFailedLogins(user.getUserId());
            user.setFailedLoginAttempts(0);
            user.setLockedUntil(null);
        }
        authRateLimiter.reset(rateKey);
        return sanitizeForSession(user);
    }

    public boolean allowRegisterAttempt(String clientIp) {
        return authRateLimiter.tryConsume("reg:" + (clientIp != null ? clientIp : "unknown"));
    }

    public void issueEmailVerificationToken(User user) {
        userTokenDAO.invalidateAllForUserAndType(user.getUserId(), UserToken.TYPE_EMAIL_VERIFY);
        String rawToken = PasswordUtil.generateRandomToken(32);
        String tokenHash = PasswordUtil.sha256Hex(rawToken);
        Timestamp expiresAt = Timestamp.from(Instant.now().plus(EMAIL_VERIFY_HOURS, ChronoUnit.HOURS));
        userTokenDAO.createToken(user.getUserId(), tokenHash, UserToken.TYPE_EMAIL_VERIFY, expiresAt);

        String link = AppConfig.getAppBaseUrl() + "/verify-email?token=" + rawToken;
        emailService.sendEmailVerification(user.getEmail(), user.getName(), link);
    }

    public boolean verifyEmailToken(String rawToken) {
        String clean = ValidationUtil.trimToNull(rawToken);
        if (clean == null) {
            return false;
        }
        String hash = PasswordUtil.sha256Hex(clean);
        Optional<UserToken> tokenOpt = userTokenDAO.findValidToken(hash, UserToken.TYPE_EMAIL_VERIFY);
        if (tokenOpt.isEmpty()) {
            return false;
        }
        UserToken token = tokenOpt.get();
        if (!userTokenDAO.markUsed(token.getTokenId())) {
            return false;
        }
        userDAO.markEmailVerified(token.getUserId());
        log.info("Verified email for userId={}", token.getUserId());
        return true;
    }

    public void initiatePasswordReset(String rawEmail) {
        String email = ValidationUtil.requireEmail(rawEmail);
        User user = userDAO.getUserByEmail(email);
        if (user == null || !user.isEnabled()) {
            // Silent return avoids account enumeration
            return;
        }
        userTokenDAO.invalidateAllForUserAndType(user.getUserId(), UserToken.TYPE_PASSWORD_RESET);
        String rawToken = PasswordUtil.generateRandomToken(32);
        String tokenHash = PasswordUtil.sha256Hex(rawToken);
        Timestamp expiresAt = Timestamp.from(Instant.now().plus(PASSWORD_RESET_MINUTES, ChronoUnit.MINUTES));
        userTokenDAO.createToken(user.getUserId(), tokenHash, UserToken.TYPE_PASSWORD_RESET, expiresAt);

        String link = AppConfig.getAppBaseUrl() + "/reset-password?token=" + rawToken;
        emailService.sendPasswordReset(user.getEmail(), user.getName(), link);
    }

    public boolean isValidPasswordResetToken(String rawToken) {
        String clean = ValidationUtil.trimToNull(rawToken);
        if (clean == null) {
            return false;
        }
        return userTokenDAO.findValidToken(PasswordUtil.sha256Hex(clean), UserToken.TYPE_PASSWORD_RESET).isPresent();
    }

    public boolean completePasswordReset(String rawToken, String newPassword) {
        String clean = ValidationUtil.trimToNull(rawToken);
        if (clean == null) {
            throw new ValidationException("Invalid or expired password reset link");
        }
        ValidationUtil.requireStrongPassword(newPassword);

        String hash = PasswordUtil.sha256Hex(clean);
        UserToken token = userTokenDAO.findValidToken(hash, UserToken.TYPE_PASSWORD_RESET)
                .orElseThrow(() -> new ValidationException("Invalid or expired password reset link"));

        if (!userTokenDAO.markUsed(token.getTokenId())) {
            throw new ValidationException("This reset link has already been used");
        }
        userDAO.upgradePasswordHash(token.getUserId(), PasswordUtil.hash(newPassword));
        userDAO.resetFailedLogins(token.getUserId());
        userTokenDAO.invalidateAllForUserAndType(token.getUserId(), UserToken.TYPE_PASSWORD_RESET);
        log.info("Completed password reset for userId={}", token.getUserId());
        return true;
    }

    public void ensureBootstrapAdmin(String adminEmail, String adminPassword) {
        if (adminEmail == null || adminEmail.isBlank() || adminPassword == null || adminPassword.isBlank()) {
            return;
        }
        String normalized = adminEmail.trim().toLowerCase();
        User existing = userDAO.getUserByEmail(normalized);
        if (existing == null) {
            User admin = new User();
            admin.setName("FashionStore Admin");
            admin.setEmail(normalized);
            admin.setPassword(PasswordUtil.hash(adminPassword));
            admin.setPhone("9000000000");
            admin.setAddress("FashionStore HQ, Bengaluru");
            admin.setRole("ADMIN");
            admin.setEmailVerified(true);
            admin.setEnabled(true);
            admin.setPasswordNeedsRehash(false);
            userDAO.registerUser(admin);
            log.info("Bootstrapped admin account email={}", normalized);
        } else if (!PasswordUtil.isBcryptHash(existing.getPassword())
                || !PasswordUtil.verify(adminPassword, existing.getPassword())) {
            userDAO.upgradePasswordHash(existing.getUserId(), PasswordUtil.hash(adminPassword));
            userDAO.resetFailedLogins(existing.getUserId());
            userDAO.markEmailVerified(existing.getUserId());
            log.info("Synchronized bootstrap admin credentials for email={}", normalized);
        }
    }

    public User getById(int userId) {
        User u = userDAO.getUserById(userId);
        return u != null ? sanitizeForSession(u) : null;
    }

    public User getByEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        return userDAO.getUserByEmail(email.trim().toLowerCase());
    }

    public boolean updateProfile(User user) {
        if (user == null || user.getUserId() <= 0) {
            throw new ValidationException("Invalid user");
        }
        user.setName(ValidationUtil.requireName(user.getName(), "Full name"));
        user.setEmail(ValidationUtil.requireEmail(user.getEmail()));
        user.setPhone(ValidationUtil.requirePhone(user.getPhone()));
        user.setAddress(ValidationUtil.requireAddress(user.getAddress()));
        return userDAO.updateUser(user);
    }

    private static User sanitizeForSession(User src) {
        User copy = new User();
        copy.setUserId(src.getUserId());
        copy.setName(src.getName());
        copy.setEmail(src.getEmail());
        copy.setPhone(src.getPhone());
        copy.setAddress(src.getAddress());
        copy.setRole(src.getRole());
        copy.setEmailVerified(src.isEmailVerified());
        copy.setEnabled(src.isEnabled());
        copy.setCreatedAt(src.getCreatedAt());
        return copy;
    }
}
