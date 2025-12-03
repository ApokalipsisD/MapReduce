package org.example.service;

import org.example.task.map.MapTask;
import org.example.task.map.MapTaskResult;
import org.example.task.reduce.ReduceTask;
import org.example.task.reduce.ReduceTaskResult;
import org.example.task.Task;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

public class Coordinator {

    private final Queue<MapTask> mapTasks = new ConcurrentLinkedQueue<>();
    private final Queue<ReduceTask> reduceTasks = new ConcurrentLinkedQueue<>();

    private final Map<Integer, Boolean> mapStatus = new ConcurrentHashMap<>();
    private final Map<Integer, Boolean> reduceStatus = new ConcurrentHashMap<>();

    private final int reduceTaskCount;
    private boolean mapDone = false;
    private boolean allDone = false;

    private final Map<Integer, List<String>> intermediateFilesByReduce = new HashMap<>();

    public Coordinator(List<String> inputFiles, int reduceTaskCount) {
        this.reduceTaskCount = reduceTaskCount;

        for (int i = 0; i < inputFiles.size(); i++) {
            mapTasks.add(new MapTask(i, inputFiles.get(i), reduceTaskCount));
            mapStatus.put(i, false);
        }

        for (int r = 0; r < reduceTaskCount; r++) {
            intermediateFilesByReduce.put(r, new ArrayList<>());
        }
    }

    public synchronized Task getNextTask() {
        if (!mapDone) {
            MapTask mt = mapTasks.poll();
            if (mt != null) {
                return Task.map(mt);
            }

            if (mapStatus.values().stream().allMatch(v -> v)) {
                mapDone = true;
                createReduceTasks();
            } else {
                return Task.none();
            }
        }

        if (!allDone) {
            ReduceTask rt = reduceTasks.poll();
            if (rt != null) {
                return Task.reduce(rt);
            }

            if (reduceStatus.values().stream().allMatch(v -> v)) {
                allDone = true;
                return Task.finish();
            }

            return Task.none();
        }

        return Task.finish();
    }

    private void createReduceTasks() {
        for (int r = 0; r < reduceTaskCount; r++) {
            reduceTasks.add(new ReduceTask(r, r, intermediateFilesByReduce.get(r)));
            reduceStatus.put(r, false);
        }
    }

    public synchronized void submitMapResult(MapTaskResult result) {
        mapStatus.put(result.taskId(), true);
        for (String file : result.generatedFiles()) {
            int reduceId = extractReduceIdFromFile(file);
            intermediateFilesByReduce.get(reduceId).add(file);
        }
    }

    private int extractReduceIdFromFile(String file) {
        String[] parts = file.split("-");
        return Integer.parseInt(parts[2]);
    }

    public synchronized void submitReduceResult(ReduceTaskResult result) {
        reduceStatus.put(result.reduceId(), true);
    }
}
