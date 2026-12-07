
package com.taskqueue.broker.service;

import com.taskqueue.broker.idempotency.IdempotencyService;
import com.taskqueue.broker.model.Task;
import com.taskqueue.broker.queue.TaskQueue;
import com.taskqueue.broker.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TaskSubmissionService{

    private final IdempotencyService idempotencyService;
    private final TaskQueue taskQueue;
    private final TaskRepository taskRepository;

    public UUID submit(Task task, String idempotencyKey){

        if(task == null){
            throw new IllegalArgumentException("Task cannot be null");
        }

        if(idempotencyKey == null || idempotencyKey.isBlank()){
            throw new IllegalArgumentException("Idempotency key cannot be empty");
        }

        // Check for an existing submission.
        UUID existingTaskId = idempotencyService.getExistingTaskId(idempotencyKey);

        if(existingTaskId != null){
            return existingTaskId;
        }

        // Atomically register the key.
        boolean registered = idempotencyService.register(idempotencyKey, task.getTaskId());

        if(!registered){
            UUID concurrentTaskId = idempotencyService.getExistingTaskId(idempotencyKey);

            if(concurrentTaskId != null){
                return concurrentTaskId;
            }

            throw new IllegalStateException("Unable to resolve concurrent task submission");
        }

        boolean persisted = false;

        try{
            // Persist task in PostgreSQL.
            taskRepository.save(task);
            persisted = true;

            // Enqueue task in Redis.
            taskQueue.enqueue(task);

            return task.getTaskId();

        }catch (RuntimeException exception){

            // Remove PostgreSQL record if it was saved.
            if(persisted){
                try{
                    taskRepository.deleteById(task.getTaskId());
                }catch(RuntimeException cleanupException){
                    exception.addSuppressed(cleanupException);
                }
            }

            // Release only if the mapping still belongs to this task.
            idempotencyService.release(idempotencyKey, task.getTaskId());

            throw exception;
        }
    }
}
