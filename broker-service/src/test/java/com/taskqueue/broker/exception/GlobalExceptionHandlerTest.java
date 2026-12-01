package com.taskqueue.broker.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class GlobalExceptionHandlerTest{

    private MockMvc mockMvc;

    @BeforeEach
    void setUp(){
        TestController controller = new TestController();
    
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void shouldReturn404WhenTaskNotFound() throws Exception{

        mockMvc.perform(get("/test/task-not-found"))
            .andExpect(status().isNotFound())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.error").value("Not Found"))
            .andExpect(jsonPath("$.message").value("Task not found with ID: " + UUID.fromString("123e4567-e89b-12d3-a456-426614174000")))
            .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void shouldReturn409WhenTaskStateIsInvalid() throws Exception{

        mockMvc.perform(get("/test/invalid-state"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409))
            .andExpect(jsonPath("$.error").value("Conflict"))
            .andExpect(jsonPath("$.message").value(
                    "Cannot perform operation 'ACK' on task "
                    + "123e4567-e89b-12d3-a456-426614174000"
                    + " because its current state is QUEUED"
            ));
    }

    @Test
    void shouldReturn409WhenTaskIsDuplicate() throws Exception{

        mockMvc.perform(get("/test/duplicate-task"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409))
            .andExpect(jsonPath("$.error").value("Conflict"))
            .andExpect(jsonPath("$.message").value(
                    "A task already exists for idempotency key: payment-123"
            ));
    }

    @Test
    void shouldReturn400WhenArgumentIsInvalid() throws Exception{

        mockMvc.perform(get("/test/invalid-argument"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.error").value("Bad Request"))
            .andExpect(jsonPath("$.message").value("Invalid task payload"));
    }

    @Test
    void shouldReturn500WhenUnexpectedExceptionOccurs() throws Exception{

        mockMvc.perform(get("/test/unexpected-error"))
            .andExpect(status().isInternalServerError())
            .andExpect(jsonPath("$.status").value(500))
            .andExpect(jsonPath("$.error").value("Internal Server Error"))
            .andExpect(jsonPath("$.message").value(
                    "An unexpected error occurred"
            ));
    }

    // Controller used only for testing GlobalExceptionHandler.
    @org.springframework.web.bind.annotation.RestController
    static class TestController{

        @org.springframework.web.bind.annotation.RequestMapping(
                value = "/test/task-not-found",
                method = org.springframework.web.bind.annotation.RequestMethod.GET)
        public void taskNotFound(){
            throw new TaskNotFoundException(
                    UUID.fromString("123e4567-e89b-12d3-a456-426614174000"));
        }
    
        @org.springframework.web.bind.annotation.RequestMapping(
                value = "/test/invalid-state",
                method = org.springframework.web.bind.annotation.RequestMethod.GET)
        public void invalidState(){
            throw new InvalidTaskStateException(
                    UUID.fromString("123e4567-e89b-12d3-a456-426614174000"),
                    "QUEUED", "ACK");
        }
    
        @org.springframework.web.bind.annotation.RequestMapping(
                value = "/test/duplicate-task",
                method = org.springframework.web.bind.annotation.RequestMethod.GET)
        public void duplicateTask(){
            throw new DuplicateTaskException("payment-123");
        }
    
        @org.springframework.web.bind.annotation.RequestMapping(
                value = "/test/invalid-argument",
                method = org.springframework.web.bind.annotation.RequestMethod.GET)
        public void invalidArgument(){
            throw new IllegalArgumentException("Invalid task payload");
        }
    
        @org.springframework.web.bind.annotation.RequestMapping(
                value = "/test/unexpected-error",
                method = org.springframework.web.bind.annotation.RequestMethod.GET)
        public void unexpectedError(){
            throw new RuntimeException("Database connection failed");
        }
    }
}
