
package com.taskqueue.broker.assignment;

import com.taskqueue.broker.model.Task;
import com.taskqueue.broker.queue.TaskQueue;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AssignmentService{

    private final TaskQueue taskQueue;

    public Optional<Task> assignTask(
            String queueName,
            String workerId,
            Duration leaseDuration){

        if(queueName == null || queueName.isBlank()){
            throw new IllegalArgumentException("Queue name cannot be empty");
        }

        if(workerId == null || workerId.isBlank()){
            throw new IllegalArgumentException("Worker ID cannot be empty");
        }

        if(leaseDuration == null
                || leaseDuration.isZero()
                || leaseDuration.isNegative()){
            throw new IllegalArgumentException("Lease duration must be positive");
        }

        return taskQueue.claimNext(queueName, workerId, leaseDuration);
    }
}

