
package com.taskqueue.broker.service;

import com.taskqueue.broker.idempotency.IdempotencyService;
import com.taskqueue.broker.model.Task;
import com.taskqueue.broker.queue.TaskQueue;
import com.taskqueue.broker.repository.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskSubmissionServiceTest{

    @Mock
    private IdempotencyService idempotencyService;

    @Mock
    private TaskQueue taskQueue;

    @Mock
    private TaskRepository taskRepository;

    @InjectMocks
    private TaskSubmissionService taskSubmissionService;

    private Task task;
    private String idempotencyKey;

    @BeforeEach
    void setUp(){
        task = new Task();
        task.setTaskId(UUID.randomUUID());
        idempotencyKey = "request-123";
    }

    @Test
    void shouldSubmitTaskSuccessfully(){

        when(idempotencyService.getExistingTaskId(idempotencyKey)).thenReturn(null);

        when(idempotencyService.register(idempotencyKey, task.getTaskId())).thenReturn(true);

        UUID result = taskSubmissionService.submit(task, idempotencyKey);

        assertEquals(task.getTaskId(), result);

        verify(taskRepository).save(task);
        verify(taskQueue).enqueue(task);
        verify(idempotencyService, never()).release(idempotencyKey, task.getTaskId());
    }

    @Test
    void shouldReturnExistingTaskIdForDuplicateSubmission(){

        UUID existingTaskId = UUID.randomUUID();

        when(idempotencyService.getExistingTaskId(idempotencyKey)).thenReturn(existingTaskId);

        UUID result = taskSubmissionService.submit(task, idempotencyKey);

        assertEquals(existingTaskId, result);

        verifyNoInteractions(taskRepository, taskQueue);
        verify(idempotencyService, never()).register(anyString(), any(UUID.class));
    }

    @Test
    void shouldReturnTaskIdWhenConcurrentSubmissionIsResolved(){

        when(idempotencyService.getExistingTaskId(idempotencyKey)).thenReturn(null, task.getTaskId());

        when(idempotencyService.register(idempotencyKey, task.getTaskId())).thenReturn(false);

        UUID result = taskSubmissionService.submit(task, idempotencyKey);

        assertEquals(task.getTaskId(), result);

        verifyNoInteractions(taskRepository, taskQueue);
    }

    @Test
    void shouldThrowWhenConcurrentSubmissionCannotBeResolved(){

        when(idempotencyService.getExistingTaskId(idempotencyKey)).thenReturn(null, null);

        when(idempotencyService.register(idempotencyKey, task.getTaskId()))
                .thenReturn(false);

        assertThrows(IllegalStateException.class,
                () -> taskSubmissionService.submit(task, idempotencyKey));

        verifyNoInteractions(taskRepository, taskQueue);
    }

    @Test
    void shouldRollbackWhenDatabasePersistenceFails() {

        when(idempotencyService.getExistingTaskId(idempotencyKey))
                .thenReturn(null);

        when(idempotencyService.register(idempotencyKey, task.getTaskId()))
                .thenReturn(true);

        doThrow(new RuntimeException("Database failure"))
                .when(taskRepository).save(task);

        assertThrows(RuntimeException.class,
                () -> taskSubmissionService.submit(task, idempotencyKey));

        verify(taskQueue, never()).enqueue(any(Task.class));
        verify(taskRepository, never()).deleteById(any(UUID.class));
        verify(idempotencyService)
                .release(idempotencyKey, task.getTaskId());
    }

    @Test
    void shouldRollbackWhenRedisEnqueueFails() {

        when(idempotencyService.getExistingTaskId(idempotencyKey))
                .thenReturn(null);

        when(idempotencyService.register(idempotencyKey, task.getTaskId()))
                .thenReturn(true);

        doThrow(new RuntimeException("Redis failure"))
                .when(taskQueue).enqueue(task);

        assertThrows(RuntimeException.class,
                () -> taskSubmissionService.submit(task, idempotencyKey));

        verify(taskRepository).save(task);
        verify(taskRepository).deleteById(task.getTaskId());
        verify(idempotencyService)
                .release(idempotencyKey, task.getTaskId());
    }

    @Test
    void shouldThrowWhenTaskIsNull() {

        assertThrows(IllegalArgumentException.class,
                () -> taskSubmissionService.submit(null, idempotencyKey));

        verifyNoInteractions(idempotencyService, taskRepository, taskQueue);
    }

    @Test
    void shouldThrowWhenIdempotencyKeyIsNull() {

        assertThrows(IllegalArgumentException.class,
                () -> taskSubmissionService.submit(task, null));

        verifyNoInteractions(idempotencyService, taskRepository, taskQueue);
    }

    @Test
    void shouldThrowWhenIdempotencyKeyIsBlank() {

        assertThrows(IllegalArgumentException.class,
                () -> taskSubmissionService.submit(task, " "));

        verifyNoInteractions(idempotencyService, taskRepository, taskQueue);
    }
}

