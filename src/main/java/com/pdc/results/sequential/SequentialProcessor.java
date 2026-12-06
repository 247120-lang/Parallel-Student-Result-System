package com.pdc.results.sequential;

import com.pdc.results.model.StudentRecord;
import java.util.List;

public class SequentialProcessor {
    public static void process(List<StudentRecord> records) {
        for (StudentRecord s : records) {
            calculateResult(s);
        }
    }

    public static void calculateResult(StudentRecord s) {
        float sum = 0;
        for (float m : s.marks) {
            // Adding slight computational weight (e.g., curve adjustment) to simulate heavy grading logic
            sum += (float) (m * Math.pow(1.001, 2)); 
        }
        s.total = sum;
        s.percentage = sum / s.marks.length;
        if (s.percentage >= 85) s.grade = 'A';
        else if (s.percentage >= 70) s.grade = 'B';
        else if (s.percentage >= 55) s.grade = 'C';
        else if (s.percentage >= 40) s.grade = 'D';
        else s.grade = 'F';
    }
}