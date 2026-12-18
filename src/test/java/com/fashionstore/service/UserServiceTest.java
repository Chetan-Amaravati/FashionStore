package com.fashionstore.service;

import com.fashionstore.dao.UserDAO;
import com.fashionstore.dao.UserTokenDAO;
import com.fashionstore.exception.ConflictException;
import com.fashionstore.exception.UnauthorizedException;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.model.User;
import com.fashionstore.model.UserToken;
import com.fashionstore.util.PasswordUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserDAO userDAO;
    @Mock
    private UserTokenDAO userTokenDAO;
    @Mock
    private EmailService emailService;

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(userDAO, userTokenDAO, emailService);
    }

    @Test
    void registerHashesPasswordWithBcryptCost12AndIssuesVerificationToken() {
        User user = new User();
        user.setName("  Test User ");
        user.setEmail("  TestUser@Example.com ");
        user.setPassword("Secret123!");
        user.setPhone("9999999999");
        user.setAddress("Mumbai, India");

        when(userDAO.emailExists("testuser@example.com")).thenReturn(false);
        when(userDAO.registerUser(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setUserId(42);
            return true;
        });

        assertTrue(userService.register(user));
        assertEquals("Test User", user.getName());
        assertEquals("testuser@example.com", user.getEmail());
        assertTrue(PasswordUtil.isBcryptHash(user.getPassword()));
        assertTrue(user.getPassword().startsWith("$2a$12$"));
        assertTrue(PasswordUtil.verify("Secret123!", user.getPassword()));
        verify(userTokenDAO).createToken(eq(42), anyString(), eq(UserToken.TYPE_EMAIL_VERIFY), any(Timestamp.class));
        verify(emailService).sendEmailVerification(eq("testuser@example.com"), eq("Test User"), contains("/verify-email?token="));
    }

    @Test
    void registerRejectsWeakPassword() {
        User user = new User();
        user.setName("Test User");
        user.setEmail("weak@example.com");
        user.setPassword("1234");
        user.setPhone("9999999999");
        user.setAddress("Mumbai, India");

        assertThrows(ValidationException.class, () -> userService.register(user));
        verify(userDAO, never()).registerUser(any());
    }

    @Test
    void registerRejectsDuplicateEmail() {
        User user = new User();
        user.setName("Test User");
        user.setEmail("dup@example.com");
        user.setPassword("Secret123!");
        user.setAddress("Delhi, India");

        when(userDAO.emailExists("dup@example.com")).thenReturn(true);

        assertThrows(ConflictException.class, () -> userService.register(user));
        verify(userDAO, never()).registerUser(any());
    }

    @Test
    void sqlInjectionPayloadCannotLogIn() {
        when(userDAO.getUserByEmail("' or '1'='1")).thenReturn(null);
        assertNull(userService.login("' OR '1'='1", "' OR '1'='1", "127.0.0.1"));

        User realUser = new User();
        realUser.setUserId(1);
        realUser.setEmail("victim@example.com");
        realUser.setPassword(PasswordUtil.hash("RealPass123!"));
        realUser.setEnabled(true);
        when(userDAO.getUserByEmail("victim@example.com")).thenReturn(realUser);

        assertNull(userService.login("victim@example.com", "' OR '1'='1", "127.0.0.1"));
        verify(userDAO).recordFailedLogin(eq(1), eq(1), isNull());
    }

    @Test
    void legacyPlaintextUserTransparentlyUpgradesToBcryptOnFirstLogin() {
        User legacy = new User();
        legacy.setUserId(7);
        legacy.setName("Legacy Buyer");
        legacy.setEmail("legacy@example.com");
        legacy.setPassword("legacy1234");
        legacy.setPasswordNeedsRehash(true);
        legacy.setEnabled(true);
        legacy.setRole("CUSTOMER");

        when(userDAO.getUserByEmail("legacy@example.com")).thenReturn(legacy);

        User loggedIn = userService.login("legacy@example.com", "legacy1234", "127.0.0.1");
        assertNotNull(loggedIn);
        assertNull(loggedIn.getPassword(), "Session user object must not retain password hash");

        ArgumentCaptor<String> hashCaptor = ArgumentCaptor.forClass(String.class);
        verify(userDAO).upgradePasswordHash(eq(7), hashCaptor.capture());
        assertTrue(PasswordUtil.isBcryptHash(hashCaptor.getValue()));
        assertTrue(PasswordUtil.verify("legacy1234", hashCaptor.getValue()));
    }

    @Test
    void lockedAccountCannotLogIn() {
        User locked = new User();
        locked.setUserId(9);
        locked.setEmail("locked@example.com");
        locked.setPassword(PasswordUtil.hash("Secret123!"));
        locked.setEnabled(true);
        locked.setLockedUntil(Timestamp.from(Instant.now().plus(10, ChronoUnit.MINUTES)));

        when(userDAO.getUserByEmail("locked@example.com")).thenReturn(locked);

        assertThrows(UnauthorizedException.class,
                () -> userService.login("locked@example.com", "Secret123!", "127.0.0.1"));
    }

    @Test
    void passwordResetValidatesAndConsumesSingleUseToken() {
        String rawToken = "reset-token-abc";
        String tokenHash = PasswordUtil.sha256Hex(rawToken);
        UserToken ut = new UserToken();
        ut.setTokenId(55L);
        ut.setUserId(11);
        ut.setTokenHash(tokenHash);
        ut.setTokenType(UserToken.TYPE_PASSWORD_RESET);
        ut.setExpiresAt(Timestamp.from(Instant.now().plus(20, ChronoUnit.MINUTES)));

        when(userTokenDAO.findValidToken(tokenHash, UserToken.TYPE_PASSWORD_RESET)).thenReturn(Optional.of(ut));
        when(userTokenDAO.markUsed(55L)).thenReturn(true);

        assertTrue(userService.completePasswordReset(rawToken, "NewStrong99!"));
        verify(userDAO).upgradePasswordHash(eq(11), argThat(PasswordUtil::isBcryptHash));
        verify(userDAO).resetFailedLogins(11);
        verify(userTokenDAO).invalidateAllForUserAndType(11, UserToken.TYPE_PASSWORD_RESET);
    }
}
