package com.fashionstore.service;

import com.fashionstore.dao.UserDAO;
import com.fashionstore.exception.ConflictException;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.model.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserDAO userDAO;

    @InjectMocks
    private UserService userService;

    @Test
    void registerNormalizesEmailAndPersistsUser() {
        User user = new User();
        user.setName("  Test User ");
        user.setEmail("  TestUser@Example.com ");
        user.setPassword("secret123");
        user.setPhone("9999999999");
        user.setAddress("Mumbai, India");

        when(userDAO.emailExists("testuser@example.com")).thenReturn(false);
        when(userDAO.registerUser(any(User.class))).thenReturn(true);

        assertTrue(userService.register(user));
        assertEquals("Test User", user.getName());
        assertEquals("testuser@example.com", user.getEmail());
        verify(userDAO).registerUser(user);
    }

    @Test
    void registerRejectsDuplicateEmail() {
        User user = new User();
        user.setName("Test User");
        user.setEmail("dup@example.com");
        user.setPassword("secret123");
        user.setAddress("Delhi");

        when(userDAO.emailExists("dup@example.com")).thenReturn(true);

        assertThrows(ConflictException.class, () -> userService.register(user));
        verify(userDAO, never()).registerUser(any());
    }

    @Test
    void registerRejectsMissingRequiredFields() {
        User user = new User();
        user.setName("");
        user.setEmail("test@example.com");

        assertThrows(ValidationException.class, () -> userService.register(user));
    }

    @Test
    void loginTrimsAndLowercasesEmail() {
        User expected = new User();
        expected.setUserId(1);
        expected.setName("Chetan");

        when(userDAO.loginUser("chetan@example.com", "pass")).thenReturn(expected);

        User actual = userService.login(" Chetan@Example.com ", "pass");
        assertNotNull(actual);
        assertEquals("Chetan", actual.getName());
    }
}
