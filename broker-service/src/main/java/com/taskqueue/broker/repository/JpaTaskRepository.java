
package com.taskqueue.broker.repository;

import com.taskqueue.broker.entity.TaskEntity;
import com.taskqueue.broker.model.Task;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
@Transactional
public class JpaTaskRepository implements TaskRepository{

    private final SpringDataTaskRepository springDataTaskRepository;

    @Override
    public Task save(Task task){
        TaskEntity entity = toEntity(task);

        TaskEntity savedEntity = springDataTaskRepository.save(entity);

        return toTask(savedEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Task> findById(UUID taskId){
        return springDataTaskRepository.findById(taskId).map(this::toTask);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Task> findAll(){
        return springDataTaskRepository.findAll().stream().map(this::toTask).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsById(UUID taskId){
        return springDataTaskRepository.existsById(taskId);
    }

    @Override
    public void deleteById(UUID taskId){
        springDataTaskRepository.deleteById(taskId);
    }

    private TaskEntity toEntity(Task task){
        return TaskEntity.builder()
                .taskId(task.getTaskId())
                .queueName(task.getQueueName())
                .taskType(task.getTaskType())
                .payload(task.getPayload())
                .priority(task.getPriority())
                .computedScore(task.getComputedScore())
                .status(task.getStatus())
                .createdAt(task.getCreatedAt())
                .startedAt(task.getStartedAt())
                .completedAt(task.getCompletedAt())
                .updatedAt(task.getUpdatedAt())
                .scheduledAt(task.getScheduledAt())
                .leasedUntil(task.getLeasedUntil())
                .nextRetryAt(task.getNextRetryAt())
                .leaseId(task.getLeaseId())
                .retryCount(task.getRetryCount())
                .deliveryCount(task.getDeliveryCount())
                .maxRetries(task.getMaxRetries())
                .idempotencyKey(task.getIdempotencyKey())
                .workerId(task.getWorkerId())
                .failureReason(task.getFailureReason())
                .metadata(task.getMetadata())
                .build();
    }

    private Task toTask(TaskEntity entity){
        return Task.builder()
                .taskId(entity.getTaskId())
                .queueName(entity.getQueueName())
                .taskType(entity.getTaskType())
                .payload(entity.getPayload())
                .priority(entity.getPriority())
                .computedScore(entity.getComputedScore())
                .status(entity.getStatus())
                .createdAt(entity.getCreatedAt())
                .startedAt(entity.getStartedAt())
                .completedAt(entity.getCompletedAt())
                .updatedAt(entity.getUpdatedAt())
                .scheduledAt(entity.getScheduledAt())
                .leasedUntil(entity.getLeasedUntil())
                .nextRetryAt(entity.getNextRetryAt())
                .leaseId(entity.getLeaseId())
                .retryCount(entity.getRetryCount())
                .deliveryCount(entity.getDeliveryCount())
                .maxRetries(entity.getMaxRetries())
                .idempotencyKey(entity.getIdempotencyKey())
                .workerId(entity.getWorkerId())
                .failureReason(entity.getFailureReason())
                .metadata(entity.getMetadata())
                .build();
    }
}
