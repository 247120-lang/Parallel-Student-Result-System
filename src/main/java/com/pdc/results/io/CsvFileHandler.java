package com.pdc.results.io;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.pdc.results.model.StudentRecord;

public class CsvFileHandler {

    /**
     * Reads student records from a CSV file.
     * Expected format: StudentID,Mark1,Mark2,Mark3,Mark4,Mark5,Mark6
     */
    public static List<StudentRecord> loadFromCsv(File file) throws IOException {
        List<StudentRecord> records = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line = br.readLine(); // Skip header row
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] parts = line.split(",");
                int id = Integer.parseInt(parts[0].trim());
                float[] marks = new float[parts.length - 1];
                for (int i = 1; i < parts.length; i++) {
                    marks[i - 1] = Float.parseFloat(parts[i].trim());
                }
                records.add(new StudentRecord(id, marks));
            }
        }
        return records;
    }

    /**
     * Exports processed student results to a new CSV file.
     */
    public static void saveToCsv(File file, List<StudentRecord> records) throws IOException {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(file))) {
            if (records.isEmpty()) return;
            int numSubjects = records.get(0).marks.length;

            // Write Header
            StringBuilder header = new StringBuilder("StudentID");
            for (int i = 1; i <= numSubjects; i++) {
                header.append(",Subject_").append(i);
            }
            header.append(",Total,Percentage,Grade\n");
            bw.write(header.toString());

            // Write Rows
            for (StudentRecord s : records) {
                StringBuilder row = new StringBuilder();
                row.append(s.studentId);
                for (float m : s.marks) {
                    row.append(",").append(String.format("%.2f", m));
                }
                row.append(",").append(String.format("%.2f", s.total));
                row.append(",").append(String.format("%.2f", s.percentage));
                row.append(",").append(s.grade).append("\n");
                bw.write(row.toString());
            }
        }
    }

    /**
     * Helper to generate a sample CSV file with N students for testing.
     */
    public static void generateSampleCsv(File file, int count, int numSubjects) throws IOException {
        Random rand = new Random(42);
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(file))) {
            StringBuilder header = new StringBuilder("StudentID");
            for (int i = 1; i <= numSubjects; i++) {
                header.append(",Subject_").append(i);
            }
            bw.write(header.append("\n").toString());

            for (int i = 1; i <= count; i++) {
                StringBuilder row = new StringBuilder().append(i);
                for (int j = 0; j < numSubjects; j++) {
                    float mark = 35.0f + rand.nextFloat() * 65.0f;
                    row.append(",").append(String.format("%.2f", mark));
                }
                bw.write(row.append("\n").toString());
            }
        }
    }
}
