package com.pdc.results.model;

import java.io.Serializable;

public class StudentRecord implements Serializable {
    private static final long serialVersionUID = 1L;
    public int studentId;
    public float[] marks; // 6 subjects
    public float total;
    public float percentage;
    public char grade;

    public StudentRecord(int studentId, float[] marks) {
        this.studentId = studentId;
        this.marks = marks;
    }
}