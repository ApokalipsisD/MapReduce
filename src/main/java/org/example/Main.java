package org.example;

import org.example.exception.FileReadWriteException;
import org.example.service.Coordinator;
import org.example.service.Worker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class Main {
    private static final Logger log = LoggerFactory.getLogger(Main.class);

    private static final String INTERMEDIATE_FILES_FOLDER = "intermediate_files";
    private static final String OUTPUT_FILES_FOLDER = "output_files";

    public static void main(String[] args) {
        try {
            Files.createDirectories(Paths.get(INTERMEDIATE_FILES_FOLDER));
            Files.createDirectories(Paths.get(OUTPUT_FILES_FOLDER));
        } catch (IOException e) {
            throw new FileReadWriteException("Failed to create folders", e);
        }

        String folderPath = "input_files";

        List<String> files;

        try (Stream<Path> stream = Files.list(Paths.get(folderPath))) {
            files = stream
                    .filter(Files::isRegularFile)
                    .map(Path::toString)
                    .collect(Collectors.toList());
        } catch (IOException e) {
            log.error(e.getMessage());
            throw new FileReadWriteException("Failed to read folder: " + folderPath, e);
        }

        Coordinator coordinator = new Coordinator(files, 4);

        for (int i = 0; i < 5; i++) {
            new Thread(new Worker(coordinator, i)).start();
        }
    }
}