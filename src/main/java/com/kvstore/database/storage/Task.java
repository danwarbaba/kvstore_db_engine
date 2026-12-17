package com.kvstore.database.storage;

import java.util.List;

public class Task<T>{
    private final long taskId;
    private final long groupId;
    private final List<T> input;

    public Task(long taskId, long groupId, List<T> input) {
        if (taskId <= 0) throw new IllegalArgumentException("Task Id must be vallid");
        if (groupId <= 0) throw new IllegalArgumentException("Group Id must be vallid");
        if (input == null) throw new IllegalArgumentException("Task cannot be null");
        if(input.isEmpty()) throw new IllegalArgumentException("Task cannot be empty");
        this.taskId = taskId;
        this.groupId = groupId;
        this.input = List.copyOf(input);
    }

    public long getTaskId() {
        return taskId;
    }
    public long getGroupId() {
        return groupId;
    }
    public List<T> getInput() {
        return input;
    }
}
