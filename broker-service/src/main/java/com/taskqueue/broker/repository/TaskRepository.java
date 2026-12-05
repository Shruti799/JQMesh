
package com.taskqueue.broker.repository;

import com.taskqueue.broker.model.Task;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TaskRepository{

    Task save(Task task);

    Optional<Task> findById(UUID taskId);

    List<Task> findAll();

    boolean existsById(UUID taskId);

    void deleteById(UUID taskId);
}

