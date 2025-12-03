package org.example.task;

import org.example.task.map.MapTask;
import org.example.task.reduce.ReduceTask;

public class Task {
    private final TaskType type;
    private final MapTask mapTask;
    private final ReduceTask reduceTask;

    private Task(TaskType type, MapTask mapTask, ReduceTask reduceTask) {
        this.type = type;
        this.mapTask = mapTask;
        this.reduceTask = reduceTask;
    }

    public static Task map(MapTask t) {
        return new Task(TaskType.MAP, t, null);
    }

    public static Task reduce(ReduceTask t) {
        return new Task(TaskType.REDUCE, null, t);
    }

    public static Task none() {
        return new Task(TaskType.NONE, null, null);
    }

    public static Task finish() {
        return new Task(TaskType.FINISH, null, null);
    }

    public TaskType getType() {
        return type;
    }

    public MapTask getMapTask() {
        return mapTask;
    }

    public ReduceTask getReduceTask() {
        return reduceTask;
    }
}
