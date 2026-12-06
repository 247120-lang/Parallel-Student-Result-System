package com.pdc.results.distributed;

import com.pdc.results.model.StudentRecord;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

public class DistributedMaster {
    public static List<StudentRecord> distributeWork(List<StudentRecord> records, String[] workerHosts, int[] ports) throws Exception {
        int numWorkers = workerHosts.length;
        ExecutorService networkPool = Executors.newFixedThreadPool(numWorkers);
        List<Future<List<StudentRecord>>> futures = new ArrayList<>();

        int chunkSize = (int) Math.ceil((double) records.size() / numWorkers);

        for (int i = 0; i < numWorkers; i++) {
            final int workerIdx = i;
            final int start = i * chunkSize;
            final int end = Math.min(start + chunkSize, records.size());
            // ArrayList is Serializable; List.subList is not
            final List<StudentRecord> chunk = new ArrayList<>(records.subList(start, end));

            futures.add(networkPool.submit(() -> {
                Registry registry = LocateRegistry.getRegistry(workerHosts[workerIdx], ports[workerIdx]);
                ResultWorker worker = (ResultWorker) registry.lookup("ResultWorker");
                return worker.processChunk(chunk);
            }));
        }

        List<StudentRecord> finalResults = new ArrayList<>(records.size());
        for (Future<List<StudentRecord>> f : futures) {
            finalResults.addAll(f.get());
        }
        networkPool.shutdown();
        return finalResults;
    }
}