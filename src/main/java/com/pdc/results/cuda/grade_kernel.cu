extern "C"
__global__ void computeGrades(float* marks, float* totals, float* percentages, char* grades, int numStudents, int numSubjects) {
    // Calculate global thread ID
    int idx = blockIdx.x * blockDim.x + threadIdx.x;

    if (idx < numStudents) {
        float sum = 0.0f;
        int offset = idx * numSubjects;

        for (int j = 0; j < numSubjects; j++) {
            sum += marks[offset + j] * 1.002001f; // Equivalent to pow(1.001, 2)
        }

        float pct = sum / numSubjects;
        totals[idx] = sum;
        percentages[idx] = pct;

        if (pct >= 85.0f) grades[idx] = 'A';
        else if (pct >= 70.0f) grades[idx] = 'B';
        else if (pct >= 55.0f) grades[idx] = 'C';
        else if (pct >= 40.0f) grades[idx] = 'D';
        else grades[idx] = 'F';
    }
}