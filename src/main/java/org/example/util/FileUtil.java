package org.example.util;

import org.example.exception.FileReadWriteException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;

public class FileUtil {

    private FileUtil() {}

    public static String readFile(String file) {
        try {
            return Files.readString(Path.of(file));
        } catch (IOException e) {
            throw new FileReadWriteException("Failed to read file: " + file, e);
        }
    }

    public static List<String> readLines(String file) {
        try {
            return Files.readAllLines(Path.of(file));
        } catch (IOException e) {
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
            throw new FileReadWriteException("Failed to write line to file: " + file, e);
        }
    }
}
