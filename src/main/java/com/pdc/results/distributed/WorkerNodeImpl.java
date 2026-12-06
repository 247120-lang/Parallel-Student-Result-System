package com.pdc.results.distributed;

import com.pdc.results.model.StudentRecord;
import com.pdc.results.parallel.ParallelProcessor;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.List;

public class WorkerNodeImpl extends UnicastRemoteObject implements ResultWorker {
    public WorkerNodeImpl() throws Exception {
        super();
    }

    @Override
    public List<StudentRecord> processChunk(List<StudentRecord> chunk) {
        try {
            // Each worker uses local multithreading to process its assigned distributed chunk!
            ParallelProcessor.process(chunk);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return chunk;
    }

    public static void main(String[] args) {
        try {
            int port = args.length > 0 ? Integer.parseInt(args[0]) : 1099;
            Registry registry = LocateRegistry.createRegistry(port);
            registry.rebind("ResultWorker", new WorkerNodeImpl());
            System.out.println("Distributed Worker Node running on port " + port + "...");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}