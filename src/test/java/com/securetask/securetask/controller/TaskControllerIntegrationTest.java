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

    @Test
    void shouldCreateTaskSuccessfully() throws Exception {

        // 1. Register a user
        String registerRequest = objectMapper.writeValueAsString(
                Map.of(
                        "username", "taskuser",
                        "email", "taskuser@example.com",
                        "password", "Test@12345"
                )
        );

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerRequest))
                .andExpect(status().isCreated());

        // 2. Login and generate JWT
        String loginRequest = objectMapper.writeValueAsString(
                Map.of(
                        "email", "taskuser@example.com",
                        "password", "Test@12345"
                )
        );

        String loginResponse = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginRequest))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String token = objectMapper.readTree(loginResponse)
                .get("token").asString();

        // 3. Create a task using JWT
        String taskRequest = objectMapper.writeValueAsString(
                Map.of(
                        "title", "Learn Spring Boot",
                        "description", "Complete integration testing",
                        "status", "PENDING"
                )
        );

        mockMvc.perform(post("/api/tasks")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(taskRequest))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Learn Spring Boot"))
                .andExpect(jsonPath("$.status").value("PENDING"));

        // 4. Verify task was saved in database
        assertEquals(1, taskRepository.count());
    }

    @Test
    void shouldGetAllTasksSuccessfully() throws Exception {

        // 1. Register user
        String registerRequest = objectMapper.writeValueAsString(
                Map.of(
                        "username", "listuser",
                        "email", "listuser@example.com",
                        "password", "Test@12345"
                )
        );

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerRequest))
                .andExpect(status().isCreated());

        // 2. Login
        String loginRequest = objectMapper.writeValueAsString(
                Map.of(
                        "email", "listuser@example.com",
                        "password", "Test@12345"
                )
        );

        String loginResponse = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginRequest))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String token = objectMapper.readTree(loginResponse)
                .get("token").asString();

        // 3. Create two tasks
        for (int i = 1; i <= 2; i++) {

            String taskRequest = objectMapper.writeValueAsString(
                    Map.of(
                            "title", "Task " + i,
                            "description", "Testing task retrieval",
                            "status", "PENDING"
                    )
            );

            mockMvc.perform(post("/api/tasks")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(taskRequest))
                    .andExpect(status().isCreated());
        }

        // 4. Retrieve all tasks
        mockMvc.perform(get("/api/tasks")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2));
    }

    @Test
    void shouldGetTaskByIdSuccessfully() throws Exception {

        // 1. Register user
        String registerRequest = objectMapper.writeValueAsString(
                Map.of(
                        "username", "singleuser",
                        "email", "singleuser@example.com",
                        "password", "Test@12345"
                )
        );

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerRequest))
                .andExpect(status().isCreated());

        // 2. Login
        String loginRequest = objectMapper.writeValueAsString(
                Map.of(
                        "email", "singleuser@example.com",
                        "password", "Test@12345"
                )
        );

        String loginResponse = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginRequest))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String token = objectMapper.readTree(loginResponse)
                .get("token").asString();

        // 3. Create a task
        String taskRequest = objectMapper.writeValueAsString(
                Map.of(
                        "title", "My First Task",
                        "description", "Testing get by ID",
                        "status", "PENDING"
                )
        );

        String taskResponse = mockMvc.perform(post("/api/tasks")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(taskRequest))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        // 4. Extract task ID
        long taskId = objectMapper.readTree(taskResponse)
                .get("id").asLong();

        // 5. Retrieve task by ID
        mockMvc.perform(get("/api/tasks/" + taskId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(taskId))
                .andExpect(jsonPath("$.title").value("My First Task"));
    }

    @Test
    void shouldUpdateTaskSuccessfully() throws Exception {

        // 1. Register user
        String registerRequest = objectMapper.writeValueAsString(
                Map.of(
                        "username", "updateuser",
                        "email", "updateuser@example.com",
                        "password", "Test@12345"
                )
        );

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerRequest))
                .andExpect(status().isCreated());

        // 2. Login
        String loginRequest = objectMapper.writeValueAsString(
                Map.of(
                        "email", "updateuser@example.com",
                        "password", "Test@12345"
                )
        );

        String loginResponse = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginRequest))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String token = objectMapper.readTree(loginResponse)
                .get("token").asString();

        // 3. Create a task
        String taskRequest = objectMapper.writeValueAsString(
                Map.of(
                        "title", "Old Task",
                        "description", "Old description",
                        "status", "PENDING"
                )
        );

        String taskResponse = mockMvc.perform(post("/api/tasks")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(taskRequest))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        long taskId = objectMapper.readTree(taskResponse)
                .get("id").asLong();

        // 4. Update the task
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

        // 1. Register user
        String registerRequest = objectMapper.writeValueAsString(
                Map.of(
                        "username", "deleteuser",
                        "email", "deleteuser@example.com",
                        "password", "Test@12345"
                )
        );

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerRequest))
                .andExpect(status().isCreated());

        // 2. Login
        String loginRequest = objectMapper.writeValueAsString(
                Map.of(
                        "email", "deleteuser@example.com",
                        "password", "Test@12345"
                )
        );

        String loginResponse = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginRequest))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String token = objectMapper.readTree(loginResponse)
                .get("token").asString();

        // 3. Create a task
        String taskRequest = objectMapper.writeValueAsString(
                Map.of(
                        "title", "Task to Delete",
                        "description", "Testing deletion",
                        "status", "PENDING"
                )
        );

        String taskResponse = mockMvc.perform(post("/api/tasks")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(taskRequest))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        long taskId = objectMapper.readTree(taskResponse)
                .get("id").asLong();

        // 4. Delete task
        mockMvc.perform(delete("/api/tasks/" + taskId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        // 5. Verify task is deleted
        assertFalse(taskRepository.existsById(taskId));
    }

    @Test
    void shouldPreventUserFromAccessingAnotherUsersTask() throws Exception {

        // 1. Register User A
        String userA = objectMapper.writeValueAsString(
                Map.of(
                        "username", "userA",
                        "email", "usera@example.com",
                        "password", "Test@12345"
                )
        );

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(userA))
                .andExpect(status().isCreated());

        // 2. Login User A
        String loginA = objectMapper.writeValueAsString(
                Map.of(
                        "email", "usera@example.com",
                        "password", "Test@12345"
                )
        );

        String responseA = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginA))
                .andReturn().getResponse().getContentAsString();

        String tokenA = objectMapper.readTree(responseA)
                .get("token").asString();

        // 3. User A creates a task
        String taskRequest = objectMapper.writeValueAsString(
                Map.of(
                        "title", "Private Task",
                        "description", "Only User A can access this",
                        "status", "PENDING"
                )
        );

        String taskResponse = mockMvc.perform(post("/api/tasks")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(taskRequest))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        long taskId = objectMapper.readTree(taskResponse)
                .get("id").asLong();

        // 4. Register User B
        String userB = objectMapper.writeValueAsString(
                Map.of(
                        "username", "userB",
                        "email", "userb@example.com",
                        "password", "Test@12345"
                )
        );

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(userB))
                .andExpect(status().isCreated());

        // 5. Login User B
        String loginB = objectMapper.writeValueAsString(
                Map.of(
                        "email", "userb@example.com",
                        "password", "Test@12345"
                )
        );

        String responseB = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginB))
                .andReturn().getResponse().getContentAsString();

        String tokenB = objectMapper.readTree(responseB)
                .get("token").asString();

        // 6. User B tries to access User A's task
        mockMvc.perform(get("/api/tasks/" + taskId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldPreventUserFromUpdatingAnotherUsersTask() throws Exception {

        // 1. Register User A
        String userA = objectMapper.writeValueAsString(
                Map.of("username", "updateA",
                        "email", "updatea@example.com",
                        "password", "Test@12345")
        );

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(userA))
                .andExpect(status().isCreated());

        // 2. Login User A
        String loginA = objectMapper.writeValueAsString(
                Map.of("email", "updatea@example.com",
                        "password", "Test@12345")
        );

        String responseA = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginA))
                .andReturn().getResponse().getContentAsString();

        String tokenA = objectMapper.readTree(responseA)
                .get("token").asString();

        // 3. User A creates a task
        String taskRequest = objectMapper.writeValueAsString(
                Map.of("title", "Original Task",
                        "description", "User A task",
                        "status", "PENDING")
        );

        String taskResponse = mockMvc.perform(post("/api/tasks")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(taskRequest))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        long taskId = objectMapper.readTree(taskResponse)
                .get("id").asLong();

        // 4. Register User B
        String userB = objectMapper.writeValueAsString(
                Map.of("username", "updateB",
                        "email", "updateb@example.com",
                        "password", "Test@12345")
        );

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(userB))
                .andExpect(status().isCreated());

        // 5. Login User B
        String loginB = objectMapper.writeValueAsString(
                Map.of("email", "updateb@example.com",
                        "password", "Test@12345")
        );

        String responseB = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginB))
                .andReturn().getResponse().getContentAsString();

        String tokenB = objectMapper.readTree(responseB)
                .get("token").asString();

        // 6. User B tries to update User A's task
        String updateRequest = objectMapper.writeValueAsString(
                Map.of("title", "Hacked Task",
                        "description", "Unauthorized update",
                        "status", "COMPLETED")
        );

        mockMvc.perform(put("/api/tasks/" + taskId)
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateRequest))
                .andExpect(status().isNotFound());

        // 7. Verify original task remains unchanged
        mockMvc.perform(get("/api/tasks/" + taskId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Original Task"));
    }

    @Test
    void shouldPreventUserFromDeletingAnotherUsersTask() throws Exception {

        // 1. Register User A
        String userA = objectMapper.writeValueAsString(
                Map.of("username", "deleteA",
                        "email", "deletea@example.com",
                        "password", "Test@12345")
        );

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(userA))
                .andExpect(status().isCreated());

        // 2. Login User A
        String loginA = objectMapper.writeValueAsString(
                Map.of("email", "deletea@example.com",
                        "password", "Test@12345")
        );

        String responseA = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginA))
                .andReturn().getResponse().getContentAsString();

        String tokenA = objectMapper.readTree(responseA)
                .get("token").asString();

        // 3. User A creates a task
        String taskRequest = objectMapper.writeValueAsString(
                Map.of("title", "Important Task",
                        "description", "Do not delete",
                        "status", "PENDING")
        );

        String taskResponse = mockMvc.perform(post("/api/tasks")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(taskRequest))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        long taskId = objectMapper.readTree(taskResponse)
                .get("id").asLong();

        // 4. Register User B
        String userB = objectMapper.writeValueAsString(
                Map.of("username", "deleteB",
                        "email", "deleteb@example.com",
                        "password", "Test@12345")
        );

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(userB))
                .andExpect(status().isCreated());

        // 5. Login User B
        String loginB = objectMapper.writeValueAsString(
                Map.of("email", "deleteb@example.com",
                        "password", "Test@12345")
        );

        String responseB = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginB))
                .andReturn().getResponse().getContentAsString();

        String tokenB = objectMapper.readTree(responseB)
                .get("token").asString();

        // 6. User B tries to delete User A's task
        mockMvc.perform(delete("/api/tasks/" + taskId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // 7. Verify task still exists
        assertTrue(taskRepository.existsById(taskId));
    }
}
