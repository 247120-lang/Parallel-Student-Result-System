package com.pdc.results;

import com.pdc.results.cuda.CudaProcessor;
import com.pdc.results.distributed.DistributedMaster;
import com.pdc.results.generator.DatasetGenerator;
import com.pdc.results.model.StudentRecord;
import com.pdc.results.parallel.ParallelProcessor;
import com.pdc.results.sequential.SequentialProcessor;

import java.util.List;

public class MainBenchmark {
    public static void main(String[] args) throws Exception {
        int numStudents = 1_000_000; // 1 Million students
        int numSubjects = 6;

        System.out.println("Generating " + numStudents + " student records...");
        List<StudentRecord> dataset1 = DatasetGenerator.generateRecords(numStudents, numSubjects);
        List<StudentRecord> dataset2 = DatasetGenerator.generateRecords(numStudents, numSubjects);
        List<StudentRecord> dataset3 = DatasetGenerator.generateRecords(numStudents, numSubjects);
        List<StudentRecord> dataset4 = DatasetGenerator.generateRecords(numStudents, numSubjects);

        // 1. Sequential Benchmark
        long start = System.nanoTime();
        SequentialProcessor.process(dataset1);
        double seqTime = (System.nanoTime() - start) / 1_000_000.0;

        // 2. Parallel (Multithreading) Benchmark
        start = System.nanoTime();
        ParallelProcessor.process(dataset2);
        double parTime = (System.nanoTime() - start) / 1_000_000.0;

        // 3. Distributed Benchmark (Requires WorkerNodeImpl running on ports 1099 & 1100)
        double distTime = 0;
        try {
            String[] hosts = {"localhost", "localhost"};
            int[] ports = {1099, 1100};
            start = System.nanoTime();
            DistributedMaster.distributeWork(dataset3, hosts, ports);
            distTime = (System.nanoTime() - start) / 1_000_000.0;
        } catch (Exception e) {
            System.out.println("[Warning] Distributed worker nodes not detected. Start WorkerNodeImpl first.");
        }

        // 4. CUDA GPU Benchmark
        double cudaTime = 0;
        try {
            start = System.nanoTime();
            CudaProcessor.process(dataset4, numSubjects);
            cudaTime = (System.nanoTime() - start) / 1_000_000.0;
        } catch (UnsatisfiedLinkError | Exception e) {
            System.out.println("[Warning] CUDA GPU execution failed. Verify NVIDIA drivers and JCuda setup.");
        }

        // Print Comparison Report
        System.out.println("\n================ PERFORMANCE BENCHMARK REPORT ================");
        System.out.printf("%-25s | %-15s | %-12s%n", "Execution Paradigm", "Time (ms)", "Speedup");
        System.out.println("--------------------------------------------------------------");
        System.out.printf("%-25s | %-15.2f | %-12s%n", "Sequential (1 Thread)", seqTime, "1.00x");
        System.out.printf("%-25s | %-15.2f | %-12.2fx%n", "Parallel (Multi-Core)", parTime, (seqTime / parTime));
        if (distTime > 0)
            System.out.printf("%-25s | %-15.2f | %-12.2fx%n", "Distributed (2 Nodes)", distTime, (seqTime / distTime));
        if (cudaTime > 0)
            System.out.printf("%-25s | %-15.2f | %-12.2fx%n", "CUDA (NVIDIA GPU)", cudaTime, (seqTime / cudaTime));
        System.out.println("==============================================================");
    }
}