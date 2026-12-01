
package com.taskqueue.broker.assignment;

import com.taskqueue.broker.model.Task;
import com.taskqueue.broker.queue.TaskQueue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AssignmentServiceTest{

    @Mock
    private TaskQueue taskQueue;

    @InjectMocks
    private AssignmentService assignmentService;

    private final String queueName = "high-priority";
    private final String workerId = "worker-1";
    private final Duration leaseDuration = Duration.ofSeconds(30);

    private Task task;

    @BeforeEach
    void setUp(){
        task = new Task();
    }

    @Test
    void shouldAssignTaskSuccessfully(){
        when(taskQueue.claimNext(queueName, workerId, leaseDuration)).thenReturn(Optional.of(task));

        Optional<Task> result = assignmentService.assignTask(queueName, workerId, leaseDuration);

        assertTrue(result.isPresent());
        assertSame(task, result.get());

        verify(taskQueue).claimNext(queueName, workerId, leaseDuration);
    }

    @Test
    void shouldReturnEmptyWhenNoTaskIsAvailable(){
        when(taskQueue.claimNext(queueName, workerId, leaseDuration)).thenReturn(Optional.empty());

        Optional<Task> result = assignmentService.assignTask(queueName, workerId, leaseDuration);

        assertTrue(result.isEmpty());

        verify(taskQueue).claimNext(queueName, workerId, leaseDuration);
    }

    @Test
    void shouldThrowExceptionWhenQueueNameIsNull(){
        assertThrows(IllegalArgumentException.class,
                () -> assignmentService.assignTask(null, workerId, leaseDuration));

        verifyNoInteractions(taskQueue);
    }

    @Test
    void shouldThrowExceptionWhenQueueNameIsBlank(){
        assertThrows(IllegalArgumentException.class,
                () -> assignmentService.assignTask(" ", workerId, leaseDuration));

        verifyNoInteractions(taskQueue);
    }

    @Test
    void shouldThrowExceptionWhenWorkerIdIsNull(){
        assertThrows(IllegalArgumentException.class,
                () -> assignmentService.assignTask(queueName, null, leaseDuration));

        verifyNoInteractions(taskQueue);
    }

    @Test
    void shouldThrowExceptionWhenWorkerIdIsBlank(){
        assertThrows(IllegalArgumentException.class,
                () -> assignmentService.assignTask(queueName, " ", leaseDuration));

        verifyNoInteractions(taskQueue);
    }

    @Test
    void shouldThrowExceptionWhenLeaseDurationIsNull(){
        assertThrows(IllegalArgumentException.class,
                () -> assignmentService.assignTask(queueName, workerId, null));

        verifyNoInteractions(taskQueue);
    }

    @Test
    void shouldThrowExceptionWhenLeaseDurationIsZero(){
        assertThrows(IllegalArgumentException.class,
                () -> assignmentService.assignTask(queueName, workerId, Duration.ZERO));

        verifyNoInteractions(taskQueue);
    }

    @Test
    void shouldThrowExceptionWhenLeaseDurationIsNegative(){
        assertThrows(IllegalArgumentException.class,
                () -> assignmentService.assignTask(queueName, workerId, Duration.ofSeconds(-10)));

        verifyNoInteractions(taskQueue);
    }
}

