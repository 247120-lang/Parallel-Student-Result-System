package com.pdc.results.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Insets;
import java.io.File;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import com.pdc.results.cuda.CudaProcessor;
import com.pdc.results.distributed.DistributedMaster;
import com.pdc.results.distributed.ResultWorker;
import com.pdc.results.io.CsvFileHandler;
import com.pdc.results.model.StudentRecord;
import com.pdc.results.parallel.ParallelProcessor;
import com.pdc.results.sequential.SequentialProcessor;

public class ResultProcessorApp extends JFrame {
    private JTextField filePathField;
    private JLabel fileInfoLabel;
    private JComboBox<String> modeSelector;
    private JLabel modeDescriptionLabel;
    private JButton browseBtn, generateBtn, runBtn, exportBtn, refreshEnvBtn;

    // Environment status labels
    private JLabel cpuInfoLabel, rmiStatusLabel, cudaStatusLabel;

    // Academic summary labels
    private JLabel totalStudentsVal, classAvgVal, passRateVal, topScoreVal, gradeDistVal;

    // Bottom progress & status
    private JProgressBar progressBar;
    private JLabel statusLabel;

    // Tables
    private DefaultTableModel benchmarkTableModel;
    private DefaultTableModel resultsTableModel;

    private File selectedFile;
    private List<StudentRecord> processedRecords;

    private static final String[] MODE_DESCRIPTIONS = {
            "Runs all 4 architectures back-to-back on the exact same dataset to compare execution time and speedup.",
            "Baseline: Processes one student at a time on a single CPU thread. Slowest, used as the 1.00x reference.",
            "Shared-Memory Multithreading: Splits records across all local CPU cores using a Java thread pool.",
            "Cluster Computing (Java RMI): Sends data chunks over network sockets to remote worker nodes (ports 1099 & 1100).",
            "GPU Acceleration (NVIDIA CUDA): Transfers flattened arrays to GPU VRAM and computes thousands of grades in parallel."
    };

    public ResultProcessorApp() {
        setTitle("Parallel & Distributed Student Result Processing System");
        setSize(1120, 780);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(new EmptyBorder(12, 12, 12, 12));

        // ================= HEADER & SYSTEM ENVIRONMENT BANNER =================
        JPanel headerPanel = new JPanel(new BorderLayout(8, 8));

        JPanel titleBox = new JPanel(new GridLayout(2, 1));
        JLabel titleLbl = new JLabel("Parallel & Distributed Student Result Processing System");
        titleLbl.setFont(new Font("SansSerif", Font.BOLD, 18));
        JLabel subTitleLbl = new JLabel("Compare Sequential, Multi-Core Parallel, Distributed RMI, and CUDA GPU performance on large student datasets");
        subTitleLbl.setForeground(new Color(90, 90, 90));
        titleBox.add(titleLbl);
        titleBox.add(subTitleLbl);

        // Environment Diagnostics Bar
        JPanel envPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 6));
        envPanel.setBackground(new Color(240, 244, 248));
        envPanel.setBorder(BorderFactory.createLineBorder(new Color(200, 210, 220)));

        cpuInfoLabel = new JLabel();
        rmiStatusLabel = new JLabel();
        cudaStatusLabel = new JLabel();
        refreshEnvBtn = new JButton("Refresh Status");
        refreshEnvBtn.setMargin(new Insets(2, 8, 2, 8));

        envPanel.add(new JLabel("<html><b>System Environment:</b></html>"));
        envPanel.add(cpuInfoLabel);
        envPanel.add(new JLabel("|"));
        envPanel.add(rmiStatusLabel);
        envPanel.add(new JLabel("|"));
        envPanel.add(cudaStatusLabel);
        envPanel.add(refreshEnvBtn);

        headerPanel.add(titleBox, BorderLayout.NORTH);
        headerPanel.add(envPanel, BorderLayout.SOUTH);

        // ================= 3-STEP WORKFLOW CARDS =================
        JPanel stepsPanel = new JPanel(new GridLayout(1, 3, 10, 10));

        // --- STEP 1: INPUT FILE ---
        JPanel step1 = createStepCard("Step 1: Load Student Marks CSV");
        filePathField = new JTextField("No file selected");
        filePathField.setEditable(false);
        fileInfoLabel = new JLabel("Format: StudentID, Sub1, Sub2, ... (or generate a sample file)");
        fileInfoLabel.setFont(new Font("SansSerif", Font.ITALIC, 11));
        fileInfoLabel.setForeground(new Color(80, 80, 80));

        JPanel step1Btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        generateBtn = new JButton("Generate Sample (500k)");
        browseBtn = new JButton("Browse CSV...");
        step1Btns.add(generateBtn);
        step1Btns.add(browseBtn);

        step1.add(filePathField);
        step1.add(fileInfoLabel);
        step1.add(step1Btns);

        // --- STEP 2: PROCESSING ENGINE ---
        JPanel step2 = createStepCard("Step 2: Select Architecture & Run");
        modeSelector = new JComboBox<>(new String[]{
                "Run All & Compare (Benchmark)",
                "Sequential (1 CPU Thread)",
                "Parallel (Multi-Core CPU)",
                "Distributed (RMI Worker Nodes)",
                "CUDA (NVIDIA GPU Acceleration)"
        });
        modeDescriptionLabel = new JLabel("<html>" + MODE_DESCRIPTIONS[0] + "</html>");
        modeDescriptionLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        modeDescriptionLabel.setForeground(new Color(60, 60, 60));

        runBtn = new JButton("▶  Calculate Student Results");
        runBtn.setFont(new Font("SansSerif", Font.BOLD, 12));
        runBtn.setBackground(new Color(30, 130, 76));
        runBtn.setForeground(Color.WHITE);
        runBtn.setEnabled(false);

        step2.add(modeSelector);
        step2.add(modeDescriptionLabel);
        step2.add(runBtn);

        // --- STEP 3: EXPORT OUTPUT ---
        JPanel step3 = createStepCard("Step 3: Save Graded Output CSV");
        JLabel exportHint = new JLabel("<html>Exports all calculated <b>Total Marks</b>, <b>Percentages</b>, and <b>Letter Grades (A–F)</b> into a new CSV file.</html>");
        exportHint.setFont(new Font("SansSerif", Font.PLAIN, 11));
        exportHint.setForeground(new Color(60, 60, 60));

        exportBtn = new JButton("⬇  Export Results to CSV");
        exportBtn.setFont(new Font("SansSerif", Font.BOLD, 12));
        exportBtn.setEnabled(false);

        step3.add(exportHint);
        step3.add(new JLabel(" "));
        step3.add(exportBtn);

        stepsPanel.add(step1);
        stepsPanel.add(step2);
        stepsPanel.add(step3);

        JPanel topWrapper = new JPanel(new BorderLayout(10, 10));
        topWrapper.add(headerPanel, BorderLayout.NORTH);
        topWrapper.add(stepsPanel, BorderLayout.CENTER);
        root.add(topWrapper, BorderLayout.NORTH);

        // ================= CENTER: BENCHMARK + ANALYTICS + RESULTS TABLE =================
        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
        splitPane.setDividerLocation(185);

        // Top Half: Benchmark Comparison Table
        benchmarkTableModel = new DefaultTableModel(
                new String[]{"Processing Architecture", "Students", "Time Taken (ms)", "Throughput (rec/sec)", "Speedup", "Status / Notes"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable benchmarkTable = new JTable(benchmarkTableModel);
        benchmarkTable.setRowHeight(24);
        styleCenterColumns(benchmarkTable, new int[]{1, 2, 3, 4});
        JScrollPane benchScroll = new JScrollPane(benchmarkTable);
        benchScroll.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(),
                "Execution Performance & Speedup Comparison (Higher Speedup = Faster)",
                TitledBorder.LEFT, TitledBorder.TOP, new Font("SansSerif", Font.BOLD, 12)
        ));

        // Bottom Half: Academic Summary Strip + Student Grades Preview
        JPanel bottomCenterPanel = new JPanel(new BorderLayout(6, 6));

        JPanel summaryBar = new JPanel(new GridLayout(1, 5, 8, 8));
        summaryBar.setBorder(BorderFactory.createTitledBorder("Class Result Summary & Grade Distribution"));
        totalStudentsVal = createMetricBox(summaryBar, "Total Students", "-");
        classAvgVal = createMetricBox(summaryBar, "Class Average", "-");
        passRateVal = createMetricBox(summaryBar, "Pass Rate (>=40%)", "-");
        topScoreVal = createMetricBox(summaryBar, "Highest Percentage", "-");
        gradeDistVal = createMetricBox(summaryBar, "Grades (A / B / C / D / F)", "-");

        resultsTableModel = new DefaultTableModel(
                new String[]{"Student ID", "Subject Marks (6 Subjects)", "Total Marks", "Percentage (%)", "Final Grade", "Result Status"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable resultsTable = new JTable(resultsTableModel);
        resultsTable.setRowHeight(22);
        styleCenterColumns(resultsTable, new int[]{0, 2, 3, 4, 5});
        JScrollPane resultsScroll = new JScrollPane(resultsTable);
        resultsScroll.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(),
                "Processed Student Results Preview (Showing first 500 records; export CSV for full dataset)",
                TitledBorder.LEFT, TitledBorder.TOP, new Font("SansSerif", Font.BOLD, 12)
        ));

        bottomCenterPanel.add(summaryBar, BorderLayout.NORTH);
        bottomCenterPanel.add(resultsScroll, BorderLayout.CENTER);

        splitPane.setTopComponent(benchScroll);
        splitPane.setBottomComponent(bottomCenterPanel);
        root.add(splitPane, BorderLayout.CENTER);

        // ================= BOTTOM STATUS & PROGRESS BAR =================
        JPanel footerPanel = new JPanel(new BorderLayout(10, 0));
        statusLabel = new JLabel("Ready. Start with Step 1: Generate a sample CSV or browse for an existing student file.");
        progressBar = new JProgressBar();
        progressBar.setPreferredSize(new Dimension(220, 18));
        progressBar.setStringPainted(true);
        progressBar.setString("Idle");

        footerPanel.add(statusLabel, BorderLayout.CENTER);
        footerPanel.add(progressBar, BorderLayout.EAST);
        root.add(footerPanel, BorderLayout.SOUTH);

        add(root);
        refreshEnvironmentStatus();
        attachListeners();
    }

    private JPanel createStepCard(String title) {
        JPanel card = new JPanel(new GridLayout(3, 1, 4, 4));
        card.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(185, 195, 205)),
                title, TitledBorder.LEFT, TitledBorder.TOP, new Font("SansSerif", Font.BOLD, 12)
        ));
        return card;
    }

    private JLabel createMetricBox(JPanel parent, String label, String initialVal) {
        JPanel box = new JPanel(new GridLayout(2, 1));
        box.setBackground(new Color(248, 250, 252));
        box.setBorder(BorderFactory.createLineBorder(new Color(220, 225, 230)));
        JLabel lbl = new JLabel(label, SwingConstants.CENTER);
        lbl.setFont(new Font("SansSerif", Font.PLAIN, 11));
        lbl.setForeground(new Color(100, 100, 100));
        JLabel val = new JLabel(initialVal, SwingConstants.CENTER);
        val.setFont(new Font("SansSerif", Font.BOLD, 13));
        box.add(lbl);
        box.add(val);
        parent.add(box);
        return val;
    }

    private void styleCenterColumns(JTable table, int[] cols) {
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        for (int c : cols) {
            table.getColumnModel().getColumn(c).setCellRenderer(centerRenderer);
        }
    }

    private void refreshEnvironmentStatus() {
        int cores = Runtime.getRuntime().availableProcessors();
        long maxMemMB = Runtime.getRuntime().maxMemory() / (1024 * 1024);
        cpuInfoLabel.setText(String.format("<html>CPU: <b>%d Logical Cores</b> (%d MB Heap)</html>", cores, maxMemMB));

        // Check RMI Worker Nodes on 1099 and 1100
        int activeNodes = 0;
        for (int port : new int[]{1099, 1100}) {
            try {
                Registry reg = LocateRegistry.getRegistry("localhost", port);
                ResultWorker w = (ResultWorker) reg.lookup("ResultWorker");
                if (w != null) activeNodes++;
            } catch (Exception ignored) {}
        }
        if (activeNodes == 2) {
            rmiStatusLabel.setText("<html>RMI Cluster: <font color='#1e824c'><b>Online (2/2 Nodes)</b></font></html>");
        } else {
            rmiStatusLabel.setText(String.format("<html>RMI Cluster: <font color='#d35400'><b>%d/2 Nodes Active</b></font></html>", activeNodes));
        }

        // Check CUDA PTX availability
        File ptx = new File("src/main/resources/grade_kernel.ptx");
        if (ptx.exists()) {
            cudaStatusLabel.setText("<html>CUDA GPU Kernel: <font color='#1e824c'><b>PTX Ready</b></font></html>");
        } else {
            cudaStatusLabel.setText("<html>CUDA GPU Kernel: <font color='#d35400'><b>PTX Not Compiled</b></font></html>");
        }
    }

    private void attachListeners() {
        refreshEnvBtn.addActionListener(e -> refreshEnvironmentStatus());

        modeSelector.addActionListener(e -> {
            int idx = modeSelector.getSelectedIndex();
            if (idx >= 0 && idx < MODE_DESCRIPTIONS.length) {
                modeDescriptionLabel.setText("<html>" + MODE_DESCRIPTIONS[idx] + "</html>");
            }
        });

        generateBtn.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setSelectedFile(new File("sample_students_500k.csv"));
            if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                File out = chooser.getSelectedFile();
                setControlsEnabled(false);
                progressBar.setIndeterminate(true);
                progressBar.setString("Generating CSV...");
                statusLabel.setText("Generating 500,000 student records with 6 subjects each...");

                new SwingWorker<Void, Void>() {
                    @Override
                    protected Void doInBackground() throws Exception {
                        CsvFileHandler.generateSampleCsv(out, 500_000, 6);
                        return null;
                    }

                    @Override
                    protected void done() {
                        selectedFile = out;
                        double sizeMB = out.length() / (1024.0 * 1024.0);
                        filePathField.setText(out.getAbsolutePath());
                        fileInfoLabel.setText(String.format("Ready: %s (%.2f MB | 500,000 rows)", out.getName(), sizeMB));
                        progressBar.setIndeterminate(false);
                        progressBar.setString("File Ready");
                        statusLabel.setText("Sample file created. Click 'Calculate Student Results' in Step 2.");
                        setControlsEnabled(true);
                    }
                }.execute();
            }
        });

        browseBtn.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                selectedFile = chooser.getSelectedFile();
                double sizeMB = selectedFile.length() / (1024.0 * 1024.0);
                filePathField.setText(selectedFile.getAbsolutePath());
                fileInfoLabel.setText(String.format("Loaded: %s (%.2f MB)", selectedFile.getName(), sizeMB));
                statusLabel.setText("File loaded. Choose an architecture in Step 2 and click Calculate.");
                runBtn.setEnabled(true);
            }
        });

        runBtn.addActionListener(e -> runProcessing());

        exportBtn.addActionListener(e -> {
            if (processedRecords == null || processedRecords.isEmpty()) return;
            JFileChooser chooser = new JFileChooser();
            chooser.setSelectedFile(new File("graded_student_results.csv"));
            if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                File out = chooser.getSelectedFile();
                try {
                    CsvFileHandler.saveToCsv(out, processedRecords);
                    JOptionPane.showMessageDialog(this,
                            "Successfully exported " + processedRecords.size() + " graded records to:\n" + out.getAbsolutePath(),
                            "Export Complete", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Export failed: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });
    }

    private void runProcessing() {
        String selectedMode = (String) modeSelector.getSelectedItem();
        setControlsEnabled(false);
        refreshEnvironmentStatus();
        benchmarkTableModel.setRowCount(0);
        resultsTableModel.setRowCount(0);
        progressBar.setIndeterminate(true);
        progressBar.setString("Processing...");
        statusLabel.setText("Loading CSV records into memory...");

        new SwingWorker<Void, Object[]>() {
            double seqBaseline = -1;

            @Override
            protected Void doInBackground() throws Exception {
                List<StudentRecord> baseRecords = CsvFileHandler.loadFromCsv(selectedFile);
                int count = baseRecords.size();
                int numSubjects = baseRecords.get(0).marks.length;
                boolean runAll = selectedMode.startsWith("Run All");

                // 1. Sequential
                if (runAll || selectedMode.startsWith("Sequential")) {
                    setStatusAsync("Running Sequential (1 Thread) baseline...");
                    List<StudentRecord> copy = cloneRecords(baseRecords);
                    long t0 = System.nanoTime();
                    SequentialProcessor.process(copy);
                    double ms = (System.nanoTime() - t0) / 1_000_000.0;
                    seqBaseline = ms;
                    processedRecords = copy;
                    publish(new Object[]{
                            "Sequential (1 Thread)",
                            String.format("%,d", count),
                            String.format("%.2f ms", ms),
                            String.format("%,.0f", count / (ms / 1000.0)),
                            "1.00x (Baseline)",
                            "Completed"
                    });
                }

                // 2. Parallel Multi-Core
                if (runAll || selectedMode.startsWith("Parallel")) {
                    setStatusAsync("Running Parallel Multi-Core CPU thread pool...");
                    List<StudentRecord> copy = cloneRecords(baseRecords);
                    long t0 = System.nanoTime();
                    ParallelProcessor.process(copy);
                    double ms = (System.nanoTime() - t0) / 1_000_000.0;
                    processedRecords = copy;
                    String speedup = (seqBaseline > 0) ? String.format("%.2fx faster", seqBaseline / ms) : "N/A";
                    publish(new Object[]{
                            "Parallel (" + Runtime.getRuntime().availableProcessors() + " CPU Threads)",
                            String.format("%,d", count),
                            String.format("%.2f ms", ms),
                            String.format("%,.0f", count / (ms / 1000.0)),
                            speedup,
                            "Completed"
                    });
                }

                // 3. Distributed RMI
                if (runAll || selectedMode.startsWith("Distributed")) {
                    setStatusAsync("Distributing chunks across RMI Worker Nodes (1099 & 1100)...");
                    List<StudentRecord> copy = cloneRecords(baseRecords);
                    try {
                        String[] hosts = {"localhost", "localhost"};
                        int[] ports = {1099, 1100};
                        long t0 = System.nanoTime();
                        processedRecords = DistributedMaster.distributeWork(copy, hosts, ports);
                        double ms = (System.nanoTime() - t0) / 1_000_000.0;
                        String speedup = (seqBaseline > 0) ? String.format("%.2fx", seqBaseline / ms) : "N/A";
                        publish(new Object[]{
                                "Distributed (2 RMI Nodes)",
                                String.format("%,d", count),
                                String.format("%.2f ms", ms),
                                String.format("%,.0f", count / (ms / 1000.0)),
                                speedup,
                                "Completed (Includes network serialization)"
                        });
                    } catch (Exception ex) {
                        publish(new Object[]{
                                "Distributed (2 RMI Nodes)",
                                String.format("%,d", count), "-", "-", "-",
                                "Skipped: Start WorkerNodeImpl on 1099 & 1100"
                        });
                    }
                }

                // 4. CUDA GPU
                if (runAll || selectedMode.startsWith("CUDA")) {
                    setStatusAsync("Offloading arrays to NVIDIA GPU via CUDA...");
                    List<StudentRecord> copy = cloneRecords(baseRecords);
                    try {
                        long t0 = System.nanoTime();
                        CudaProcessor.process(copy, numSubjects);
                        double ms = (System.nanoTime() - t0) / 1_000_000.0;
                        processedRecords = copy;
                        String speedup = (seqBaseline > 0) ? String.format("%.2fx faster", seqBaseline / ms) : "N/A";
                        publish(new Object[]{
                                "CUDA (NVIDIA GPU)",
                                String.format("%,d", count),
                                String.format("%.2f ms", ms),
                                String.format("%,.0f", count / (ms / 1000.0)),
                                speedup,
                                "Completed (Includes PCIe Host-Device transfer)"
                        });
                    } catch (Throwable ex) {
                        ex.printStackTrace();
                        publish(new Object[]{
                                "CUDA (NVIDIA GPU)",
                                String.format("%,d", count), "-", "-", "-",
                                "Error: " + ex.getClass().getSimpleName() + " - " + ex.getMessage()
                        });
                    }
                }
                return null;
            }

            private void setStatusAsync(String msg) {
                SwingUtilities.invokeLater(() -> statusLabel.setText(msg));
            }

            @Override
            protected void process(List<Object[]> chunks) {
                for (Object[] row : chunks) {
                    benchmarkTableModel.addRow(row);
                }
            }

            @Override
            protected void done() {
                progressBar.setIndeterminate(false);
                if (processedRecords != null && !processedRecords.isEmpty()) {
                    updateAnalyticsSummary(processedRecords);

                    int limit = Math.min(500, processedRecords.size());
                    for (int i = 0; i < limit; i++) {
                        StudentRecord s = processedRecords.get(i);
                        StringBuilder marksStr = new StringBuilder();
                        for (int j = 0; j < s.marks.length; j++) {
                            marksStr.append(String.format("%.1f", s.marks[j]));
                            if (j < s.marks.length - 1) marksStr.append(" | ");
                        }
                        String passStatus = (s.grade == 'F') ? "FAIL" : "PASS";
                        resultsTableModel.addRow(new Object[]{
                                s.studentId,
                                marksStr.toString(),
                                String.format("%.2f", s.total),
                                String.format("%.2f%%", s.percentage),
                                s.grade,
                                passStatus
                        });
                    }
                    exportBtn.setEnabled(true);
                    progressBar.setString("Done");
                    statusLabel.setText(String.format("Complete! Processed %,d student records. Click 'Export Results to CSV' to save.", processedRecords.size()));
                } else {
                    progressBar.setString("Attention");
                    statusLabel.setText("No records processed. Check that selected workers or CUDA PTX are active.");
                }
                setControlsEnabled(true);
            }
        }.execute();
    }

    private void updateAnalyticsSummary(List<StudentRecord> records) {
        int total = records.size();
        double sumPct = 0;
        double maxPct = 0;
        int passed = 0;
        int countA = 0, countB = 0, countC = 0, countD = 0, countF = 0;

        for (StudentRecord s : records) {
            sumPct += s.percentage;
            if (s.percentage > maxPct) maxPct = s.percentage;
            if (s.grade != 'F') passed++;
            switch (s.grade) {
                case 'A' -> countA++;
                case 'B' -> countB++;
                case 'C' -> countC++;
                case 'D' -> countD++;
                default -> countF++;
            }
        }

        totalStudentsVal.setText(String.format("%,d", total));
        classAvgVal.setText(String.format("%.2f%%", sumPct / total));
        passRateVal.setText(String.format("%.1f%%", (passed * 100.0) / total));
        topScoreVal.setText(String.format("%.2f%%", maxPct));
        gradeDistVal.setText(String.format("%d / %d / %d / %d / %d", countA, countB, countC, countD, countF));
    }

    private List<StudentRecord> cloneRecords(List<StudentRecord> source) {
        List<StudentRecord> copy = new ArrayList<>(source.size());
        for (StudentRecord s : source) {
            copy.add(new StudentRecord(s.studentId, s.marks.clone()));
        }
        return copy;
    }

    private void setControlsEnabled(boolean enabled) {
        browseBtn.setEnabled(enabled);
        generateBtn.setEnabled(enabled);
        runBtn.setEnabled(enabled && selectedFile != null);
        modeSelector.setEnabled(enabled);
        refreshEnvBtn.setEnabled(enabled);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {}
            new ResultProcessorApp().setVisible(true);
        });
    }
}