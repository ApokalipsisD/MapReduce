package org.example.util;

import org.example.exception.FileReadWriteException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;

public class FileUtil {
    private static final Logger log = LoggerFactory.getLogger(FileUtil.class);

    public static String readFile(String file) {
        try {
            return Files.readString(Path.of(file));
        } catch (IOException e) {
            log.error(e.getMessage());
            throw new FileReadWriteException("Failed to read file: " + file, e);
        }
    }

    public static List<String> readLines(String file) {
        try {
            return Files.readAllLines(Path.of(file));
        } catch (IOException e) {
            log.error(e.getMessage());
            throw new FileReadWriteException("Failed to read lines from file: " + file, e);
        }
    }

    public static void appendLine(String file, String line) {
        try {
            Files.write(
                    Path.of(file),
                    (line + System.lineSeparator()).getBytes(),
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND
            );
        } catch (IOException e) {
            log.error(e.getMessage());
            throw new FileReadWriteException("Failed to write line to file: " + file, e);
        }
    }
}
