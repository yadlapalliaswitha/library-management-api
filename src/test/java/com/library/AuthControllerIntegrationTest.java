package com.library;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.library.dto.AuthDTO;
import com.library.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * AuthController integration tests — Spring Boot 4 / Java 25.
 * Covers registration, login, and error cases.
 * Uses Java 25 record constructor for DTOs (no setters needed).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("AuthController Integration Tests")
class AuthControllerIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired UserRepository userRepository;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
    }

    // ------------------------------------------------------------------ //
    @Nested
    @DisplayName("POST /api/auth/register")
    class Register {

        @Test
        @DisplayName("registers a new user and returns JWT token")
        void registersNewUser() throws Exception {
            // Java 25 record constructor — no builder needed for DTOs
            var request = new AuthDTO.RegisterRequest("alice", "password123");

            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.token", notNullValue()))
                    .andExpect(jsonPath("$.username", is("alice")))
                    .andExpect(jsonPath("$.role", is("ROLE_USER")));
        }

        @Test
        @DisplayName("returns 409 when username already exists")
        void returns409ForDuplicateUsername() throws Exception {
            var request = new AuthDTO.RegisterRequest("bob", "pass123");

            // Register once
            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated());

            // Register again — same username
            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message", containsString("bob")));
        }

        @Test
        @DisplayName("returns 400 when username is blank")
        void returns400ForBlankUsername() throws Exception {
            var request = new AuthDTO.RegisterRequest("", "pass123");

            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors.username", notNullValue()));
        }
    }

    // ------------------------------------------------------------------ //
    @Nested
    @DisplayName("POST /api/auth/login")
    class Login {

        @BeforeEach
        void registerUser() throws Exception {
            var reg = new AuthDTO.RegisterRequest("carol", "secret99");
            mockMvc.perform(post("/api/auth/register")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(reg)));
        }

        @Test
        @DisplayName("logs in with correct credentials and returns JWT")
        void loginsWithValidCredentials() throws Exception {
            var request = new AuthDTO.LoginRequest("carol", "secret99");

            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.token", notNullValue()))
                    .andExpect(jsonPath("$.username", is("carol")));
        }

        @Test
        @DisplayName("returns 401 for wrong password")
        void returns401ForWrongPassword() throws Exception {
            var request = new AuthDTO.LoginRequest("carol", "wrongpass");

            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error", is("Unauthorized")));
        }

        @Test
        @DisplayName("returns 401 for unknown user")
        void returns401ForUnknownUser() throws Exception {
            var request = new AuthDTO.LoginRequest("nobody", "pass");

            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isUnauthorized());
        }
    }
}
