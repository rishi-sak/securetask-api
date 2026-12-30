package com.securetask.securetask.controller;

import com.securetask.securetask.repository.TaskRepository;
import com.securetask.securetask.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TaskControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TaskRepository taskRepository;

    // Helper methods
    private void registerUser(String username, String email, String password)
            throws Exception {

        String request = objectMapper.writeValueAsString(
                Map.of(
                        "username", username,
                        "email", email,
                        "password", password
                )
        );

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated());
    }

    private String loginUser(String email, String password)
            throws Exception {

        String request = objectMapper.writeValueAsString(
                Map.of(
                        "email", email,
                        "password", password
                )
        );

        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return objectMapper.readTree(response)
                .get("token")
                .asString();
    }

    private long createTask(String token, String title,
                            String description, String status)
            throws Exception {

        String request = objectMapper.writeValueAsString(
                Map.of(
                        "title", title,
                        "description", description,
                        "status", status
                )
        );

        String response = mockMvc.perform(post("/api/tasks")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return objectMapper.readTree(response)
                .get("id")
                .asLong();
    }

    @Test
    void shouldCreateTaskSuccessfully() throws Exception {

        // Register user
        registerUser(
                "taskuser",
                "taskuser@example.com",
                "Test@12345"
        );

        // Login and get JWT
        String token = loginUser(
                "taskuser@example.com",
                "Test@12345"
        );

        // Create task
        long taskId = createTask(
                token,
                "My First Task",
                "Testing task creation",
                "PENDING"
        );
    }


    @Test
    void shouldGetAllTasksSuccessfully() throws Exception {

        // 1. Register user using helper
        registerUser(
                "listuser",
                "listuser@example.com",
                "Test@12345"
        );

        // 2. Login using helper and get JWT
        String token = loginUser(
                "listuser@example.com",
                "Test@12345"
        );

        long taskId = createTask(
                token,
                "My First Task",
                "Testing task creation",
                "PENDING"
        );

         createTask(
                token,
                "My Second Task",
                "Testing task creation",
                "PENDING"
        );

        // 4. Retrieve all tasks
        mockMvc.perform(get("/api/tasks")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2));
    }


    @Test
    void shouldGetTaskByIdSuccessfully() throws Exception {
        // 1. user
        registerUser("username", "email@example.com", "Test@12345");

        String token = loginUser("email@example.com", "Test@12345");

        // 2. Create a task
        long taskId = createTask(
                token,
                "My First Task",
                "Testing task creation",
                "PENDING"
        );

        // 3. Retrieve task by ID
        mockMvc.perform(get("/api/tasks/" + taskId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(taskId))
                .andExpect(jsonPath("$.title").value("My First Task"));
    }

    @Test
    void shouldUpdateTaskSuccessfully() throws Exception {
        // 1. User
        registerUser("username", "email@example.com", "Test@12345");

        String token = loginUser("email@example.com", "Test@12345");

        // 2. Create a task
        long taskId = createTask(
                token,
                "My First Task",
                "Testing task creation",
                "PENDING"
        );

        // 3. Update the task
        String updateRequest = objectMapper.writeValueAsString(
                Map.of(
                        "title", "Updated Task",
                        "description", "Updated description",
                        "status", "COMPLETED"
                )
        );

        mockMvc.perform(put("/api/tasks/" + taskId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateRequest))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated Task"))
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void shouldDeleteTaskSuccessfully() throws Exception {
        // 1. User
        registerUser("username", "email@example.com", "Test@12345");

        String token = loginUser("email@example.com", "Test@12345");

        long taskId = createTask(
                token,
                "My First Task",
                "Testing task creation",
                "PENDING"
        );

        // 3. Delete task
        mockMvc.perform(delete("/api/tasks/" + taskId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        // 4. Verify task is deleted
        assertFalse(taskRepository.existsById(taskId));
    }

    @Test
    void shouldPreventUserFromAccessingAnotherUsersTask() throws Exception {
        // 1. User A
        registerUser("userA", "usera@example.com", "Test@12345");
        String tokenA = loginUser("usera@example.com", "Test@12345");

        // 2. User A creates a task
        long taskId = createTask(
                tokenA,
                "My First Task",
                "Testing task creation",
                "PENDING"
        );

        // 3. User B
        registerUser("userB", "userb@example.com", "Test@12345");
        String tokenB = loginUser("userb@example.com", "Test@12345");


        // 4. User B tries to access User A's task
        mockMvc.perform(get("/api/tasks/" + taskId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldPreventUserFromUpdatingAnotherUsersTask() throws Exception {

        // 1. User A
        registerUser("userA", "usera@example.com", "Test@12345");

        String tokenA = loginUser("usera@example.com", "Test@12345");

        long taskId = createTask(
                tokenA,
                "Original Task",
                "Only User A can update this",
                "PENDING"
        );

        // 2. User B
        registerUser("userB", "userb@example.com", "Test@12345");

        String tokenB = loginUser("userb@example.com", "Test@12345");

        String updateRequest = objectMapper.writeValueAsString(
                Map.of(
                        "title", "Hacked Task",
                        "description", "Trying to update another user's task",
                        "status", "COMPLETED"
                )
        );

        // 3.  B attempts to update User A's task.
        mockMvc.perform(put("/api/tasks/" + taskId)
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateRequest))
                .andExpect(status().isNotFound());

        // 4.  User A verifies that the original task is unchanged.
        mockMvc.perform(get("/api/tasks/" + taskId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Original Task"));
    }

    @Test
    void shouldPreventUserFromDeletingAnotherUsersTask() throws Exception {

        // 1.  User A
        registerUser("userA", "usera@example.com", "Test@12345");
        String tokenA = loginUser("usera@example.com", "Test@12345");

        // 2. User A creates a task
        long taskId = createTask(
                tokenA,
                "My First Task",
                "Testing task creation",
                "PENDING"
        );

        // 3. User B
        registerUser("userB", "userb@example.com", "Test@12345");
        String tokenB = loginUser("userb@example.com", "Test@12345");

        // 4. User B tries to delete User A's task
        mockMvc.perform(delete("/api/tasks/" + taskId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // 5. Verify task still exists
        assertTrue(taskRepository.existsById(taskId));
    }


    @Test
    void shouldReturn404WhenTaskDoesNotExist() throws Exception {

        registerUser("missinguser", "missing@example.com", "Test@12345");

        String token = loginUser("missing@example.com", "Test@12345");

        mockMvc.perform(get("/api/tasks/99999")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturn404WhenUpdatingNonExistingTask() throws Exception {

        registerUser("updateuser", "update@example.com", "Test@12345");

        String token = loginUser("update@example.com", "Test@12345");

        String request = objectMapper.writeValueAsString(
                Map.of(
                        "title", "Updated Task",
                        "description", "Testing missing task",
                        "status", "COMPLETED"
                )
        );

        mockMvc.perform(put("/api/tasks/99999")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturn404WhenDeletingNonExistingTask() throws Exception {

        registerUser("deleteuser", "delete@example.com", "Test@12345");

        String token = loginUser("delete@example.com", "Test@12345");

        mockMvc.perform(delete("/api/tasks/99999")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldOnlyReturnTasksBelongingToAuthenticatedUser() throws Exception {

        // Register and authenticate User A
        registerUser("userA", "usera@example.com", "Test@12345");

        String tokenA = loginUser("usera@example.com", "Test@12345");

        createTask(tokenA, "User A Task", "Private task A", "PENDING");

        // Register and authenticate User B
        registerUser("userB", "userb@example.com", "Test@12345");

        String tokenB = loginUser("userb@example.com", "Test@12345");

        createTask(tokenB, "User B Task", "Private task B", "PENDING");

        // User A requests their task list
        mockMvc.perform(get("/api/tasks")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].title").value("User A Task"));
    }

    @Test
    void shouldRejectTaskWithBlankTitle() throws Exception {

        registerUser("validationuser", "validation@example.com", "Test@12345");

        String token = loginUser("validation@example.com", "Test@12345");

        String request = objectMapper.writeValueAsString(
                Map.of(
                        "title", " ",
                        "description", "Valid description",
                        "status", "PENDING"
                )
        );

        mockMvc.perform(post("/api/tasks")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectTaskWithTitleExceeding100Characters() throws Exception {

        registerUser("longtitleuser", "longtitle@example.com", "Test@12345");

        String token = loginUser("longtitle@example.com", "Test@12345");

        String longTitle = "A".repeat(101);

        String request = objectMapper.writeValueAsString(
                Map.of(
                        "title", longTitle,
                        "description", "Valid description",
                        "status", "PENDING"
                )
        );

        mockMvc.perform(post("/api/tasks")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectZeroPageSize() throws Exception {

        registerUser("pageuser", "page@example.com", "Test@12345");

        String token = loginUser("page@example.com", "Test@12345");

        mockMvc.perform(get("/api/tasks")
                        .param("page", "0")
                        .param("size", "0")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }

}
