package com.pdc.results.distributed;

import com.pdc.results.model.StudentRecord;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

public interface ResultWorker extends Remote {
    List<StudentRecord> processChunk(List<StudentRecord> chunk) throws RemoteException;
}