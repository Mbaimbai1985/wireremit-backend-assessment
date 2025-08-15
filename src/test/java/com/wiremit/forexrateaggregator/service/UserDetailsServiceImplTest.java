package com.wiremit.forexrateaggregator.service;

import com.wiremit.forexrateaggregator.TestDataFactory;
import com.wiremit.forexrateaggregator.entity.User;
import com.wiremit.forexrateaggregator.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserDetailsServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserDetailsServiceImpl userDetailsService;

    private User testUser;

    @BeforeEach
    void setUp() {
        testUser = TestDataFactory.createTestUser();
    }

    @Test
    void loadUserByUsername_UserExists_ReturnsUserDetails() {
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        UserDetails result = userDetailsService.loadUserByUsername("testuser");
        assertNotNull(result);
        assertEquals("testuser", result.getUsername());
        assertEquals(testUser.getPassword(), result.getPassword());
        assertTrue(result.isEnabled());
        assertTrue(result.isAccountNonExpired());
        assertTrue(result.isAccountNonLocked());
        assertTrue(result.isCredentialsNonExpired());
        assertEquals(1, result.getAuthorities().size());
        assertTrue(result.getAuthorities().stream()
                .anyMatch(auth -> auth.getAuthority().equals("ROLE_USER")));

        verify(userRepository).findByUsername("testuser");
    }

    @Test
    void loadUserByUsername_AdminUser_ReturnsUserDetailsWithAdminRole() {
        User adminUser = TestDataFactory.createTestAdmin();
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(adminUser));
        UserDetails result = userDetailsService.loadUserByUsername("admin");
        assertNotNull(result);
        assertEquals("admin", result.getUsername());
        assertEquals(1, result.getAuthorities().size());
        assertTrue(result.getAuthorities().stream()
                .anyMatch(auth -> auth.getAuthority().equals("ROLE_ADMIN")));

        verify(userRepository).findByUsername("admin");
    }

    @Test
    void loadUserByUsername_UserNotFound_ThrowsException() {
        when(userRepository.findByUsername("nonexistent")).thenReturn(Optional.empty());
        UsernameNotFoundException exception = assertThrows(UsernameNotFoundException.class,
                () -> userDetailsService.loadUserByUsername("nonexistent"));

        assertEquals("User Not Found with username: nonexistent", exception.getMessage());

        verify(userRepository).findByUsername("nonexistent");
    }

    @Test
    void loadUserByUsername_DisabledUser_ReturnsDisabledUserDetails() {
        testUser.setEnabled(false);
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        UserDetails result = userDetailsService.loadUserByUsername("testuser");
        assertNotNull(result);
        assertFalse(result.isEnabled());
        assertTrue(result.isAccountNonExpired());
        assertTrue(result.isAccountNonLocked());
        assertTrue(result.isCredentialsNonExpired());

        verify(userRepository).findByUsername("testuser");
    }

    @Test
    void loadUserByUsername_NullUsername_ThrowsException() {
        UsernameNotFoundException exception = assertThrows(UsernameNotFoundException.class,
                () -> userDetailsService.loadUserByUsername(null));

        assertEquals("User Not Found with username: null", exception.getMessage());

        verify(userRepository).findByUsername(null);
    }

    @Test
    void loadUserByUsername_EmptyUsername_ThrowsException() {
        when(userRepository.findByUsername("")).thenReturn(Optional.empty());
        UsernameNotFoundException exception = assertThrows(UsernameNotFoundException.class,
                () -> userDetailsService.loadUserByUsername(""));

        assertEquals("User Not Found with username: ", exception.getMessage());

        verify(userRepository).findByUsername("");
    }
}