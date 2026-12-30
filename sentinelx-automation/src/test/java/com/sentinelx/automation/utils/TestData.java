package com.sentinelx.automation.utils;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class TestData {
    private TestData() {
    }

    /** Short unique suffix so parallel tests never share data. */
    public static String unique(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    /** Loads a JSON array from src/test/resources/testdata. */
    public static List<Map<String, Object>> rows(String file) {
        try (InputStream in = TestData.class.getResourceAsStream("/testdata/" + file)) {
            return new ObjectMapper().readValue(in, new TypeReference<>() { });
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read test data " + file, e);
        }
    }

    /** Adapts JSON rows to a TestNG DataProvider. */
    public static Object[][] provider(String file) {
        return rows(file).stream().map(row -> new Object[]{row}).toArray(Object[][]::new);
    }
}
