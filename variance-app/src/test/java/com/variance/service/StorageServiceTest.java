package com.variance.service;

import com.variance.model.AppData;
import com.variance.model.Branch;
import com.variance.model.ItemType;
import com.variance.model.VarianceRecord;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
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
    @Test
    void verifyAtomicSave() throws IOException {
        // Sample test object
        List<String> testData = new ArrayList<>();
        testData.add("Sample");

        // Save data
        storageService.saveData(testData);

        // Verify temporary file does not exist after save
        File tempFile = new File(TEST_FILE + ".tmp");
        assertFalse(tempFile.exists());

        // Verify main file exists
        File mainFile = new File(TEST_FILE);
        assertTrue(mainFile.exists());
    }

    @Test
    void saveAndLoadApplicationData() throws IOException {
        AppData appData = new AppData();
        appData.getBranches().add(new Branch("branch-1", "Labasa"));
        appData.getItemTypes().add(new ItemType("item-1", "Milk", true));
        appData.getEntries().add(new VarianceRecord(
                "branch-1", "item-1", LocalDate.of(2026, 12, 1), new BigDecimal("125.50")));

        storageService.saveData(appData);
        AppData loaded = storageService.loadData(AppData.class);

        assertNotNull(loaded);
        assertEquals("Labasa", loaded.getBranches().getFirst().getName());
        assertEquals("Milk", loaded.getItemTypes().getFirst().getName());
        assertEquals(LocalDate.of(2026, 12, 1), loaded.getEntries().getFirst().getDate());
        assertEquals(new BigDecimal("125.50"), loaded.getEntries().getFirst().getAmount());
    }
}