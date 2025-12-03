package org.example.task.reduce;

import java.util.List;

public record ReduceTask(int taskId, int reduceId, List<String> intermediateFiles) {}