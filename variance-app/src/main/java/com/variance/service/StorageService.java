package com.variance.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.File;
import java.io.IOException;

/**
 * A service to persist and load application data (JSON) safely.
 */
public class StorageService {

    private final ObjectMapper objectMapper;
    private final File storageFile;

    public StorageService(String filePath) {
        this.objectMapper = new ObjectMapper();
        this.storageFile = new File(filePath);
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
        if (!storageFile.exists()) {
            return null;
        }
        return objectMapper.readValue(storageFile, clazz);
    }

    /**
     * Saves data atomically to the file.
     *
     * @param data Object to serialize and save.
     * @throws IOException on write error.
     */
    public void saveData(Object data) throws IOException {
        File tempFile = new File(storageFile.getAbsolutePath() + ".tmp");
        objectMapper.writeValue(tempFile, data);
        if (!tempFile.renameTo(storageFile)) {
            throw new IOException("Failed to overwrite " + storageFile.getName());
        }
    }
}