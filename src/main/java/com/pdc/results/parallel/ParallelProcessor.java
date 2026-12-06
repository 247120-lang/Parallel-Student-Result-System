package com.pdc.results.parallel;

import com.pdc.results.model.StudentRecord;
import com.pdc.results.sequential.SequentialProcessor;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

public class ParallelProcessor {
    public static void process(List<StudentRecord> records) throws InterruptedException, ExecutionException {
        int numThreads = Runtime.getRuntime().availableProcessors();
        ExecutorService executor = Executors.newFixedThreadPool(numThreads);
        
        int chunkSize = (int) Math.ceil((double) records.size() / numThreads);
        List<Callable<Void>> tasks = new ArrayList<>();

        for (int i = 0; i < records.size(); i += chunkSize) {
            final int start = i;
            final int end = Math.min(i + chunkSize, records.size());
            tasks.add(() -> {
                for (int j = start; j < end; j++) {
                    SequentialProcessor.calculateResult(records.get(j));
                }
                return null;
            });
        }

        executor.invokeAll(tasks);
        executor.shutdown();
    }
}