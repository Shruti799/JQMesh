
package com.taskqueue.broker.repository;

import com.taskqueue.broker.model.Task;
import com.taskqueue.broker.model.TaskPriority;
import com.taskqueue.broker.model.TaskStatus;
import com.taskqueue.broker.model.TaskType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
@Import(JpaTaskRepository.class)
class JpaTaskRepositoryTest{

    @Autowired
    private TaskRepository taskRepository;

    @Test
    void shouldSaveAndRetrieveTask(){
        UUID taskId = UUID.randomUUID();
        Instant now = Instant.now();

        Task task = Task.builder()
                .taskId(taskId)
                .queueName("email-queue")
                .taskType(TaskType.EMAIL)
                .payload("{\"to\":\"test@example.com\"}")
                .priority(TaskPriority.HIGH)
                .computedScore(100.0)
                .status(TaskStatus.QUEUED)
                .createdAt(now)
                .updatedAt(now)
                .retryCount(0)
                .deliveryCount(0)
                .maxRetries(3)
                .metadata(Map.of("source", "test"))
                .build();

        Task savedTask = taskRepository.save(task);

        assertNotNull(savedTask);
        assertEquals(taskId, savedTask.getTaskId());

        Task retrievedTask = taskRepository.findById(taskId).orElseThrow();

        assertEquals(taskId, retrievedTask.getTaskId());
        assertEquals("email-queue", retrievedTask.getQueueName());
        assertEquals(TaskType.EMAIL, retrievedTask.getTaskType());
        assertEquals(TaskPriority.HIGH, retrievedTask.getPriority());
        assertEquals(TaskStatus.QUEUED, retrievedTask.getStatus());
        assertEquals(task.getPayload(), retrievedTask.getPayload());
        assertEquals(task.getMetadata(), retrievedTask.getMetadata());
    }

    @Test
    void shouldReturnAllTasks(){
        Task task1 = createTask("queue-1");
        Task task2 = createTask("queue-2");

        taskRepository.save(task1);
        taskRepository.save(task2);

        assertTrue(taskRepository.findAll().size() >= 2);
    }

    @Test
    void shouldCheckIfTaskExists(){
        Task task = createTask("email-queue");

        taskRepository.save(task);

        assertTrue(taskRepository.existsById(task.getTaskId()));
        assertFalse(taskRepository.existsById(UUID.randomUUID()));
    }

    @Test
    void shouldDeleteTask(){
        Task task = createTask("email-queue");

        taskRepository.save(task);
        taskRepository.deleteById(task.getTaskId());

        assertFalse(taskRepository.existsById(task.getTaskId()));
    }

    private Task createTask(String queueName){
        Instant now = Instant.now();

        return Task.builder()
                .taskId(UUID.randomUUID())
                .queueName(queueName)
                .taskType(TaskType.EMAIL)
                .payload("{}")
                .priority(TaskPriority.MEDIUM)
                .status(TaskStatus.QUEUED)
                .createdAt(now)
                .updatedAt(now)
                .retryCount(0)
                .deliveryCount(0)
                .maxRetries(3)
                .build();
    }
}
