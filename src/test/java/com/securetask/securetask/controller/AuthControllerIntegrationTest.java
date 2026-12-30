
package com.securetask.securetask.controller;

import tools.jackson.databind.ObjectMapper;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import com.securetask.securetask.entity.User;
import com.securetask.securetask.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldRegisterUserSuccessfully() throws Exception {

        String requestBody = """
                {
                    "username": "testuser",
                    "email": "testuser@example.com",
                    "password": "Test@12345"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated());

        User savedUser = userRepository
                .findByEmail("testuser@example.com")
                .orElseThrow();

        assertEquals("testuser", savedUser.getUsername());

        assertNotEquals("Test@12345", savedUser.getPassword());

        assertTrue(passwordEncoder.matches(
                "Test@12345",
                savedUser.getPassword()
        ));
    }

    @Test
    void shouldRejectDuplicateEmail() throws Exception {

        String firstRequest = """
            {
                "username": "testuser1",
                "email": "duplicate@example.com",
                "password": "Test@12345"
            }
            """;

        String secondRequest = """
            {
                "username": "testuser2",
                "email": "duplicate@example.com",
                "password": "Test@12345"
            }
            """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(firstRequest))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(secondRequest))
                .andExpect(status().isConflict());

        assertEquals(
                1,
                userRepository.countByEmail("duplicate@example.com")
        );


    }

    @Test
    void shouldLoginUserAndGenerateJwtToken() throws Exception {

        // First, register a user
        String registerRequest = """
            {
                "username": "loginuser",
                "email": "login@example.com",
                "password": "Test@12345"
            }
            """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerRequest))
                .andExpect(status().isCreated());

        // Now, login using the same credentials
        String loginRequest = """
            {
                "email": "login@example.com",
                "password": "Test@12345"
            }
            """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginRequest))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.type").value("Bearer"));
    }


    @Test
    void shouldRejectInvalidLoginCredentials() throws Exception {

        // Register a user first
        String registerRequest = """
            {
                "username": "invaliduser",
                "email": "invalid@example.com",
                "password": "Correct@123"
            }
            """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerRequest))
                .andExpect(status().isCreated());

        // Attempt login with an incorrect password
        String loginRequest = """
            {
                "email": "invalid@example.com",
                "password": "Wrong@123"
            }
            """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginRequest))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldAccessProtectedEndpointWithValidJwt() throws Exception {

        // Register user
        String registerRequest = """
            {
                "username": "jwtuser",
                "email": "jwt@example.com",
                "password": "Test@12345"
            }
            """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerRequest))
                .andExpect(status().isCreated());

        // Login and extract JWT
        String loginRequest = """
            {
                "email": "jwt@example.com",
                "password": "Test@12345"
            }
            """;

        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginRequest))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String token = objectMapper.readTree(response)
                .get("token")
                .asString();

        // Access protected endpoint
        mockMvc.perform(get("/api/test/profile")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString("jwt@example.com")
                ));
    }

    @Test
    void shouldRejectAccessWithoutJwt() throws Exception {

        mockMvc.perform(get("/api/test/profile"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldAllowAdminAccessToDashboard() throws Exception {

        String adminPassword = System.getenv("ADMIN_PASSWORD");

        assertNotNull(adminPassword,
                "ADMIN_PASSWORD environment variable must be set");

        String loginRequest = objectMapper.writeValueAsString(
                java.util.Map.of(
                        "email", "admin@securetask.com",
                        "password", adminPassword
                )
        );

        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginRequest))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String token = objectMapper.readTree(response)
                .get("token")
                .asString();

        // Access admin dashboard
        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }


    @Test
    void shouldRejectInvalidJwtToken() throws Exception {

        mockMvc.perform(get("/api/test/profile")
                        .header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectMalformedAuthorizationHeader() throws Exception {

        mockMvc.perform(get("/api/test/profile")
                        .header("Authorization", "InvalidToken"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectEmptyBearerToken() throws Exception {

        mockMvc.perform(get("/api/test/profile")
                        .header("Authorization", "Bearer "))
                .andExpect(status().isUnauthorized());
    }

}

