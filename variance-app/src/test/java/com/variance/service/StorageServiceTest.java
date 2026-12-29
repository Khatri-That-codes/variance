package com.variance.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test suite for StorageService.
 */
class StorageServiceTest {

    private static final String TEST_FILE = "test_data.json";
    private StorageService storageService;

    @BeforeEach
    void setUp() {
        storageService = new StorageService(TEST_FILE);
    }

    @AfterEach
    void tearDown() {
        new File(TEST_FILE).delete();
    }

    @Test
    void saveAndLoadData() throws IOException {
        // Sample test object
        List<String> testData = new ArrayList<>();
        testData.add("Milk");
        testData.add("Flour");

        // Save data
        storageService.saveData(testData);

        // Load data
        List<?> loadedData = storageService.loadData(ArrayList.class);
        assertNotNull(loadedData);
        assertEquals(2, loadedData.size());
        assertEquals("Milk", loadedData.get(0));
        assertEquals("Flour", loadedData.get(1));
    }

    @Test
    void loadNonExistentFile() throws IOException {
        // Attempt to load data from non-existent file
        List<?> data = storageService.loadData(ArrayList.class);
        assertNull(data);
    }
}