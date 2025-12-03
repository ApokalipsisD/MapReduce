package org.example.service;

import org.example.task.KeyValue;
import org.example.task.Task;
import org.example.task.TaskType;
import org.example.task.map.MapTask;
import org.example.task.map.MapTaskResult;
import org.example.task.reduce.ReduceTask;
import org.example.task.reduce.ReduceTaskResult;
import org.example.util.FileUtil;
import org.example.util.MapReduceLibrary;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Worker implements Runnable {
    private static final Logger log = LoggerFactory.getLogger(Worker.class);

    private static final String INTERMEDIATE_FILES_FOLDER = "intermediate_files";
    private static final String OUTPUT_FILES_FOLDER = "output_files";

    private final Coordinator coordinator;
    private final int id;

    public Worker(Coordinator coordinator, int id) {
        this.coordinator = coordinator;
        this.id = id;
    }

    @Override
    public void run() {
        while (true) {
            Task task = coordinator.getNextTask();

            if (task.getType() == TaskType.MAP) {
                executeMap(task.getMapTask());
            } else if (task.getType() == TaskType.REDUCE) {
                executeReduce(task.getReduceTask());
            } else if (task.getType() == TaskType.FINISH) {
                log.info("Worker {} finished.", id);
                break;
            }
        }
    }

    private void executeMap(MapTask task) {
        String content = FileUtil.readFile(task.fileName());
        List<KeyValue> kvList = MapReduceLibrary.map(content);

        Set<String> outputFiles = new HashSet<>();

        for (KeyValue kv : kvList) {
            int r = (kv.key().hashCode() & Integer.MAX_VALUE) % task.reduceTaskCount();

            String fileName = "mr-" + task.taskId() + "-" + r;
            Path path = Paths.get(INTERMEDIATE_FILES_FOLDER, fileName);

            FileUtil.appendLine(path.toString(), kv.key() + " " + kv.value());

            outputFiles.add(path.toString());
        }

        coordinator.submitMapResult(new MapTaskResult(task.taskId(), outputFiles));
    }

    private void executeReduce(ReduceTask rt) {
        Map<String, List<String>> grouped = new HashMap<>();

        for (String file : rt.intermediateFiles()) {
            List<String> lines = FileUtil.readLines(file);
            for (String line : lines) {
                String[] parts = line.split(" ");
                grouped.computeIfAbsent(parts[0], k -> new ArrayList<>()).add(parts[1]);
            }
        }

        List<String> keys = new ArrayList<>(grouped.keySet());
        Collections.sort(keys);

        Path outputPath = Paths.get(OUTPUT_FILES_FOLDER, "mr-out-" + rt.reduceId());

        for (String key : keys) {
            String out = MapReduceLibrary.reduce(grouped.get(key));
            FileUtil.appendLine(outputPath.toString(), key + " " + out);
        }

        coordinator.submitReduceResult(new ReduceTaskResult(rt.reduceId(), outputPath.toString()));
    }
}
