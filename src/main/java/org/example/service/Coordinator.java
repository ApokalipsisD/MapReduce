package org.example.service;

import org.example.task.map.MapTask;
import org.example.task.map.MapTaskResult;
import org.example.task.reduce.ReduceTask;
import org.example.task.reduce.ReduceTaskResult;
import org.example.task.Task;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

public class Coordinator {
    private static final Logger log = LoggerFactory.getLogger(Coordinator.class);
    private static final long TIMEOUT_MS = 10000;

    private final Queue<MapTask> mapTasks = new ConcurrentLinkedQueue<>();
    private final Queue<ReduceTask> reduceTasks = new ConcurrentLinkedQueue<>();

    private final Map<Integer, Boolean> mapStatus = new ConcurrentHashMap<>();
    private final Map<Integer, Boolean> reduceStatus = new ConcurrentHashMap<>();

    private final Map<Integer, Long> mapStartTimes = new ConcurrentHashMap<>();
    private final Map<Integer, Long> reduceStartTimes = new ConcurrentHashMap<>();
    private final Map<Integer, String> mapInputFiles = new ConcurrentHashMap<>();

    private final int reduceTaskCount;
    private boolean mapDone = false;
    private boolean allDone = false;

    private final Map<Integer, List<String>> intermediateFilesByReduce = new HashMap<>();

    public Coordinator(List<String> inputFiles, int reduceTaskCount) {
        this.reduceTaskCount = reduceTaskCount;

        for (int i = 0; i < inputFiles.size(); i++) {
            mapTasks.add(new MapTask(i, inputFiles.get(i), reduceTaskCount));
            mapStatus.put(i, false);
            mapInputFiles.put(i, inputFiles.get(i));
        }

        for (int r = 0; r < reduceTaskCount; r++) {
            intermediateFilesByReduce.put(r, new ArrayList<>());
        }
    }

    public synchronized Task getNextTask() {
        if (!mapDone) {
            long now = System.currentTimeMillis();

            for (MapTask lost : findExpiredMapTasks(now)) {
                log.info("Reassigning MAP task (timeout): {}", lost.taskId());

                String originalFile = restoreMapInputFile(lost.taskId());
                mapTasks.add(new MapTask(lost.taskId(), originalFile, reduceTaskCount));

                mapStartTimes.remove(lost.taskId());
            }

            MapTask mt = mapTasks.poll();
            if (mt != null) {
                mapStartTimes.put(mt.taskId(), now);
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
            long now = System.currentTimeMillis();

            for (ReduceTask lost : findExpiredReduceTasks(now)) {
                log.info("Reassigning REDUCE task (timeout): {}", lost.reduceId());
                reduceTasks.add(lost);
                reduceStartTimes.remove(lost.reduceId());
            }

            ReduceTask rt = reduceTasks.poll();
            if (rt != null) {
                reduceStartTimes.put(rt.reduceId(), now);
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

    private List<MapTask> findExpiredMapTasks(long now) {
        List<MapTask> expired = new ArrayList<>();

        for (Map.Entry<Integer, Long> entry : mapStartTimes.entrySet()) {
            int id = entry.getKey();
            long start = entry.getValue();

            if (now - start > TIMEOUT_MS && !Boolean.TRUE.equals(mapStatus.get(id))) {
                expired.add(new MapTask(id, null, reduceTaskCount));
            }
        }
        return expired;
    }

    private List<ReduceTask> findExpiredReduceTasks(long now) {
        List<ReduceTask> expired = new ArrayList<>();

        for (Map.Entry<Integer, Long> entry : reduceStartTimes.entrySet()) {
            int id = entry.getKey();
            long start = entry.getValue();

            if (now - start > TIMEOUT_MS && !Boolean.TRUE.equals(reduceStatus.get(id))) {
                expired.add(new ReduceTask(id, id, intermediateFilesByReduce.get(id)));
            }
        }
        return expired;
    }

    private void createReduceTasks() {
        for (int r = 0; r < reduceTaskCount; r++) {
            reduceTasks.add(new ReduceTask(r, r, intermediateFilesByReduce.get(r)));
            reduceStatus.put(r, false);
        }
    }

    public synchronized void submitMapResult(MapTaskResult result) {
        mapStatus.put(result.taskId(), true);
        mapStartTimes.remove(result.taskId());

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
        reduceStartTimes.remove(result.reduceId());
    }

    private String restoreMapInputFile(int mapId) {
        return mapInputFiles.get(mapId);
    }
}
