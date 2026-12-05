package edu.wsu.capstone.app.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

class PasswordEncoderTest {

    private final PasswordEncoder encoder =
            new SecurityConfig().passwordEncoder();

    @Test
    void passwordIsHashedAndCanBeVerified() {
        String rawPassword = "TestDemo";

        String encodedPassword = encoder.encode(rawPassword);

        assertNotEquals(rawPassword, encodedPassword);
        assertTrue(encoder.matches(rawPassword, encodedPassword));
    }

    @Test
    void incorrectPasswordDoesNotMatch() {
        String encodedPassword = encoder.encode("TestDemo");

        assertFalse(encoder.matches("wrong", encodedPassword));
    }

    @Test
    void samePasswordProducesDifferentHashes() {
        String firstHash = encoder.encode("TestDemo");
        String secondHash = encoder.encode("TestDemo");

        assertNotEquals(firstHash, secondHash);
        assertTrue(encoder.matches("TestDemo", firstHash));
        assertTrue(encoder.matches("TestDemo", secondHash));
    }
}
