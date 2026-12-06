package com.pdc.results.cuda;

import com.pdc.results.model.StudentRecord;
import jcuda.*;
import jcuda.driver.*;
import java.util.List;

import static jcuda.driver.JCudaDriver.*;

public class CudaProcessor {
    public static void process(List<StudentRecord> records, int numSubjects) {
        int numStudents = records.size();

        // 1. Initialize JCuda Driver API
        JCudaDriver.setExceptionsEnabled(true);
        cuInit(0);
        CUdevice device = new CUdevice();
        cuDeviceGet(device, 0);
        CUcontext context = new CUcontext();
        cuCtxCreate(context, 0, device);

        // 2. Load the compiled PTX module
        CUmodule module = new CUmodule();
        cuModuleLoad(module, "src/main/resources/grade_kernel.ptx");
        CUfunction function = new CUfunction();
        cuModuleGetFunction(function, module, "computeGrades");

        // 3. Flatten Object List to Primitive Arrays (Host Memory)
        float[] hostMarks = new float[numStudents * numSubjects];
        for (int i = 0; i < numStudents; i++) {
            System.arraycopy(records.get(i).marks, 0, hostMarks, i * numSubjects, numSubjects);
        }
        float[] hostTotals = new float[numStudents];
        float[] hostPercentages = new float[numStudents];
        byte[] hostGrades = new byte[numStudents];

        // 4. Allocate GPU Device Memory (VRAM)
        CUdeviceptr devMarks = new CUdeviceptr();
        CUdeviceptr devTotals = new CUdeviceptr();
        CUdeviceptr devPercentages = new CUdeviceptr();
        CUdeviceptr devGrades = new CUdeviceptr();

        cuMemAlloc(devMarks, (long) numStudents * numSubjects * Sizeof.FLOAT);
        cuMemAlloc(devTotals, (long) numStudents * Sizeof.FLOAT);
        cuMemAlloc(devPercentages, (long) numStudents * Sizeof.FLOAT);
        cuMemAlloc(devGrades, (long) numStudents * Sizeof.BYTE);

        // Copy input marks from Host RAM to GPU VRAM
        cuMemcpyHtoD(devMarks, Pointer.to(hostMarks), (long) numStudents * numSubjects * Sizeof.FLOAT);

        // 5. Setup Kernel Parameters & Launch Grid
        Pointer kernelParameters = Pointer.to(
            Pointer.to(devMarks),
            Pointer.to(devTotals),
            Pointer.to(devPercentages),
            Pointer.to(devGrades),
            Pointer.to(new int[]{numStudents}),
            Pointer.to(new int[]{numSubjects})
        );

        int blockSizeX = 256;
        int gridSizeX = (int) Math.ceil((double) numStudents / blockSizeX);

        cuLaunchKernel(function,
            gridSizeX, 1, 1,      // Grid dimension
            blockSizeX, 1, 1,     // Block dimension
            0, null,              // Shared memory & stream
            kernelParameters, null
        );
        cuCtxSynchronize();

        // 6. Copy Results back from GPU VRAM to Host RAM
        cuMemcpyDtoH(Pointer.to(hostTotals), devTotals, (long) numStudents * Sizeof.FLOAT);
        cuMemcpyDtoH(Pointer.to(hostPercentages), devPercentages, (long) numStudents * Sizeof.FLOAT);
        cuMemcpyDtoH(Pointer.to(hostGrades), devGrades, (long) numStudents * Sizeof.BYTE);

        // Map back to StudentRecord objects
        for (int i = 0; i < numStudents; i++) {
            StudentRecord s = records.get(i);
            s.total = hostTotals[i];
            s.percentage = hostPercentages[i];
            s.grade = (char) hostGrades[i];
        }

        // 7. Free GPU Memory
        cuMemFree(devMarks);
        cuMemFree(devTotals);
        cuMemFree(devPercentages);
        cuMemFree(devGrades);
        cuCtxDestroy(context);
    }
}