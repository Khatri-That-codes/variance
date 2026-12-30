package com.variance.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * A service to persist and load application data (JSON) safely.
 */
public class StorageService {

    private final ObjectMapper objectMapper;
    private final Path storageFile;

    public StorageService(String filePath) {
        this(Path.of(filePath));
    }

    public StorageService(Path storageFile) {
        this.objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        this.storageFile = storageFile;
    }

    /**
     * Loads data from JSON.
     *
     * @param clazz The class type of the data to load.
     * @param <T>   Generic type of the data.
     * @return Loaded data or null if file does not exist.
     * @throws IOException on invalid JSON or read error.
     */
    public <T> T loadData(Class<T> clazz) throws IOException {
        if (Files.notExists(storageFile)) {
            return null;
        }
        return objectMapper.readValue(storageFile.toFile(), clazz);
    }

    /**
     * Saves data atomically to the file.
     *
     * @param data Object to serialize and save.
     * @throws IOException on write error.
     */
    public void saveData(Object data) throws IOException {
        Path parent = storageFile.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path tempFile = storageFile.resolveSibling(storageFile.getFileName() + ".tmp");
        try {
            objectMapper.writeValue(tempFile.toFile(), data);
            try {
                Files.move(tempFile, storageFile, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tempFile, storageFile, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }
}