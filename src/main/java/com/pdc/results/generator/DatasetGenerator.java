package com.pdc.results.generator;

import com.pdc.results.model.StudentRecord;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class DatasetGenerator {
    public static List<StudentRecord> generateRecords(int count, int numSubjects) {
        List<StudentRecord> records = new ArrayList<>(count);
        Random rand = new Random(42); // Fixed seed for fair benchmarking
        for (int i = 0; i < count; i++) {
            float[] marks = new float[numSubjects];
            for (int j = 0; j < numSubjects; j++) {
                marks[j] = 35.0f + rand.nextFloat() * 65.0f; // Marks between 35 and 100
            }
            records.add(new StudentRecord(i + 1, marks));
        }
        return records;
    }
}