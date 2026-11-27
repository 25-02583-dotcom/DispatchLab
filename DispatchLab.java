import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.*;
import java.util.List;

public class DispatchLab extends JFrame {

    static class Process {
        String id;
        int arrivalTime;
        int burstTime;
        int remainingTime;
        int completionTime;
        int turnaroundTime;
        int waitingTime;
        int responseTime;
        int firstStart = -1;
        int order;

        Process(String id, int arrivalTime, int burstTime, int order) {
            this.id = id;
            this.arrivalTime = arrivalTime;
            this.burstTime = burstTime;
            this.remainingTime = burstTime;
            this.order = order;
        }

        Process copy() {
            return new Process(id, arrivalTime, burstTime, order);
        }
    }

    static class Segment {
        String processId;
        int start;
        int end;

        Segment(String processId, int start, int end) {
            this.processId = processId;
            this.start = start;
            this.end = end;
        }
    }

    static class Result {
        String algorithm;
        List<Process> processes;
        List<Segment> timeline;

        Result(String algorithm, List<Process> processes, List<Segment> timeline) {
            this.algorithm = algorithm;
            this.processes = processes;
            this.timeline = timeline;
        }
    }

    static class GanttChartPanel extends JPanel {
        private final List<Segment> timeline;
        private static final Color[] PALETTE = {
                new Color(145, 206, 224),
                new Color(246, 208, 110),
                new Color(224, 176, 224),
                new Color(240, 168, 150),
                new Color(163, 217, 177),
                new Color(185, 198, 238)
        };

        GanttChartPanel(List<Segment> timeline) {
            this.timeline = timeline;
            setPreferredSize(new Dimension(920, 66));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
            setBackground(Color.WHITE);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (timeline == null || timeline.isEmpty()) return;

            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int startTime = timeline.get(0).start;
            int endTime = timeline.get(timeline.size() - 1).end;
            int totalSpan = Math.max(1, endTime - startTime);

            int leftPad = 8;
            int rightPad = 24;
            int barTop = 4;
            int barHeight = 36;
            int availWidth = Math.max(200, getWidth() - leftPad - rightPad);

            Map<String, Color> colorMap = new LinkedHashMap<>();
            g2.setFont(new Font("SansSerif", Font.BOLD, 12));
            FontMetrics fm = g2.getFontMetrics();

            for (Segment s : timeline) {
                int x1 = leftPad + (int) Math.round(((s.start - startTime) / (double) totalSpan) * availWidth);
                int x2 = leftPad + (int) Math.round(((s.end - startTime) / (double) totalSpan) * availWidth);
                int w = Math.max(24, x2 - x1);

                boolean isIdle = "IDLE".equalsIgnoreCase(s.processId);
                Color fill = isIdle
                        ? new Color(225, 228, 232)
                        : colorMap.computeIfAbsent(s.processId, k -> PALETTE[colorMap.size() % PALETTE.length]);

                g2.setColor(fill);
                g2.fillRect(x1, barTop, w, barHeight);

                g2.setColor(new Color(85, 92, 102));
                g2.drawRect(x1, barTop, w, barHeight);

                g2.setColor(new Color(30, 35, 42));
                g2.setFont(new Font("SansSerif", Font.BOLD, 12));
                int textX = x1 + Math.max(4, (w - fm.stringWidth(s.processId)) / 2);
                int textY = barTop + (barHeight + fm.getAscent() - fm.getDescent()) / 2;
                g2.drawString(s.processId, textX, textY);

                g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
                g2.setColor(new Color(90, 98, 110));
                g2.drawString(String.valueOf(s.start), x1, barTop + barHeight + 15);
            }

            Segment last = timeline.get(timeline.size() - 1);
            int lastX = leftPad + (int) Math.round(((last.end - startTime) / (double) totalSpan) * availWidth);
            g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
            g2.setColor(new Color(90, 98, 110));
            g2.drawString(String.valueOf(last.end), lastX, barTop + barHeight + 15);
        }
    }

    private JTable processTable;
    private DefaultTableModel tableModel;
    private JTextField txtQuantum;
    private JComboBox<String> cmbAlgorithm;
    private JTextArea txtOutput;
    private JPanel ganttContainer;
    private JScrollPane ganttScroll;

    public DispatchLab() {
        setTitle("CPU Scheduling Algorithm Simulator - GUI");
        setSize(1080, 820);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        initComponents();
    }

    private void initComponents() {
        setLayout(new BorderLayout(10, 10));

        // Top Panel (Table + Controls)
        JPanel panelTop = new JPanel(new BorderLayout(5, 5));
        panelTop.setBorder(BorderFactory.createTitledBorder("Process Queue Configuration"));

        tableModel = new DefaultTableModel(new Object[]{"Process ID", "Arrival Time", "Burst Time"}, 0);
        processTable = new JTable(tableModel);

        // Default sample rows
        tableModel.addRow(new Object[]{"P0", 0, 5});
        tableModel.addRow(new Object[]{"P1", 1, 3});
        tableModel.addRow(new Object[]{"P2", 2, 8});
        tableModel.addRow(new Object[]{"P3", 3, 6});

        JScrollPane tableScroll = new JScrollPane(processTable);
        tableScroll.setPreferredSize(new Dimension(getWidth(), 150));
        panelTop.add(tableScroll, BorderLayout.CENTER);

        // Controls & Options Panel
        JPanel panelControls = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        JButton btnAdd = new JButton("Add Process");
        JButton btnRemove = new JButton("Remove Selected");

        panelControls.add(btnAdd);
        panelControls.add(btnRemove);

        panelControls.add(new JLabel("Algorithm:"));
        String[] algorithms = {
                "First Come, First Served (FCFS)",
                "Shortest Job First (SJF)",
                "Shortest Remaining Time First (SRTF)",
                "Round Robin (RR)",
                "All Algorithms & Comparison"
        };
        cmbAlgorithm = new JComboBox<>(algorithms);
        panelControls.add(cmbAlgorithm);

        panelControls.add(new JLabel("Time Quantum:"));
        txtQuantum = new JTextField("2", 4);
        txtQuantum.setEnabled(false);
        panelControls.add(txtQuantum);

        JButton btnRun = new JButton("Run Simulation");
        panelControls.add(btnRun);

        panelTop.add(panelControls, BorderLayout.SOUTH);
        add(panelTop, BorderLayout.NORTH);

        // Center Panel: Resizable SplitPane for Gantt Charts and Text Output
        ganttContainer = new JPanel();
        ganttContainer.setLayout(new BoxLayout(ganttContainer, BoxLayout.Y_AXIS));
        ganttContainer.setBackground(Color.WHITE);
        ganttContainer.setBorder(new EmptyBorder(8, 12, 8, 12));

        ganttScroll = new JScrollPane(ganttContainer);
        ganttScroll.getVerticalScrollBar().setUnitIncrement(16);
        ganttScroll.setBorder(BorderFactory.createTitledBorder("Gantt Chart / Timeline"));

        txtOutput = new JTextArea();
        txtOutput.setEditable(false);
        Font readableMono = new Font("Consolas", Font.PLAIN, 14);
        if (!"Consolas".equalsIgnoreCase(readableMono.getFamily())) {
            readableMono = new Font(Font.MONOSPACED, Font.PLAIN, 14);
        }
        txtOutput.setFont(readableMono);
        txtOutput.setForeground(new Color(28, 32, 38));
        txtOutput.setBackground(new Color(252, 253, 255));
        txtOutput.setMargin(new Insets(12, 16, 12, 16));

        JScrollPane outputScroll = new JScrollPane(txtOutput);
        outputScroll.getVerticalScrollBar().setUnitIncrement(16);
        outputScroll.setBorder(BorderFactory.createTitledBorder("Simulation Results & Comparison"));

        JSplitPane centerSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, ganttScroll, outputScroll);
        centerSplit.setDividerLocation(160);
        centerSplit.setResizeWeight(0.30);
        add(centerSplit, BorderLayout.CENTER);

        // Action Listeners
        btnAdd.addActionListener(e -> {
            int rowCount = tableModel.getRowCount();
            tableModel.addRow(new Object[]{"P" + rowCount, rowCount, 4});
        });

        btnRemove.addActionListener(e -> {
            int selectedRow = processTable.getSelectedRow();
            if (selectedRow != -1) {
                tableModel.removeRow(selectedRow);
            } else {
                JOptionPane.showMessageDialog(this, "Please select a process row to remove.", "Warning", JOptionPane.WARNING_MESSAGE);
            }
        });

        cmbAlgorithm.addActionListener(e -> {
            String selected = (String) cmbAlgorithm.getSelectedItem();
            boolean needsQuantum = selected != null && (selected.contains("Round Robin") || selected.contains("All Algorithms"));
            txtQuantum.setEnabled(needsQuantum);
        });

        btnRun.addActionListener(e -> runSimulation());
    }

    private void renderGanttCharts(List<Result> results) {
        ganttContainer.removeAll();
        for (Result r : results) {
            JPanel block = new JPanel();
            block.setLayout(new BoxLayout(block, BoxLayout.Y_AXIS));
            block.setBackground(Color.WHITE);
            block.setAlignmentX(Component.LEFT_ALIGNMENT);

            JLabel lbl = new JLabel(r.algorithm);
            lbl.setFont(new Font("SansSerif", Font.BOLD, 12));
            lbl.setAlignmentX(Component.LEFT_ALIGNMENT);

            GanttChartPanel chart = new GanttChartPanel(r.timeline);
            chart.setAlignmentX(Component.LEFT_ALIGNMENT);

            block.add(lbl);
            block.add(Box.createVerticalStrut(4));
            block.add(chart);
            block.add(Box.createVerticalStrut(10));

            ganttContainer.add(block);
        }
        ganttContainer.revalidate();
        ganttContainer.repaint();
    }

    private void runSimulation() {
        try {
            int rowCount = tableModel.getRowCount();
            if (rowCount == 0) {
                JOptionPane.showMessageDialog(this, "Please add at least one process.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            List<Process> processes = new ArrayList<>();
            HashSet<String> usedIds = new HashSet<>();

            for (int i = 0; i < rowCount; i++) {
                Object idObj = tableModel.getValueAt(i, 0);
                Object atObj = tableModel.getValueAt(i, 1);
                Object btObj = tableModel.getValueAt(i, 2);

                if (idObj == null || atObj == null || btObj == null) {
                    JOptionPane.showMessageDialog(this, "Missing value in row " + (i + 1) + ".", "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                String id = idObj.toString().trim();
                if (id.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Process ID in row " + (i + 1) + " cannot be empty.", "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                if (!usedIds.add(id)) {
                    JOptionPane.showMessageDialog(this, "Duplicate Process ID found: " + id, "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                int at = Integer.parseInt(atObj.toString().trim());
                int bt = Integer.parseInt(btObj.toString().trim());

                if (at < 0 || bt <= 0) {
                    JOptionPane.showMessageDialog(this, "Arrival Time must be >= 0 and Burst Time must be > 0.", "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                processes.add(new Process(id, at, bt, i));
            }

            int quantum = 2;
            String selectedAlgo = (String) cmbAlgorithm.getSelectedItem();

            if (selectedAlgo.contains("Round Robin") || selectedAlgo.contains("All Algorithms")) {
                try {
                    quantum = Integer.parseInt(txtQuantum.getText().trim());
                    if (quantum <= 0) {
                        JOptionPane.showMessageDialog(this, "Time Quantum must be at least 1.", "Error", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(this, "Please enter a valid integer for Time Quantum.", "Invalid Input", JOptionPane.ERROR_MESSAGE);
                    return;
                }
            }

            List<Result> results = new ArrayList<>();
            if (selectedAlgo.contains("First Come") || selectedAlgo.contains("All Algorithms")) {
                results.add(fcfs(processes));
            }
            if (selectedAlgo.contains("Shortest Job") || selectedAlgo.contains("All Algorithms")) {
                results.add(sjf(processes));
            }
            if (selectedAlgo.contains("Shortest Remaining") || selectedAlgo.contains("All Algorithms")) {
                results.add(srtf(processes));
            }
            if (selectedAlgo.contains("Round Robin") || selectedAlgo.contains("All Algorithms")) {
                results.add(roundRobin(processes, quantum));
            }

            renderGanttCharts(results);

            StringBuilder sb = new StringBuilder();
            for (Result r : results) {
                sb.append(formatResult(r)).append("\n\n");
            }

            if (selectedAlgo.contains("All Algorithms")) {
                sb.append(formatComparison(results));
            }

            txtOutput.setText(sb.toString());
            txtOutput.setCaretPosition(0);

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter valid integers for Arrival Time and Burst Time.", "Invalid Input", JOptionPane.ERROR_MESSAGE);
        }
    }

    // --- Scheduling Algorithms Backend Logic ---

    static List<Process> copyProcesses(List<Process> original) {
        List<Process> copy = new ArrayList<>();
        for (Process p : original) {
            copy.add(p.copy());
        }
        return copy;
    }

    static void addSegment(List<Segment> timeline, String id, int start, int end) {
        if (start == end) return;
        if (!timeline.isEmpty()) {
            Segment last = timeline.get(timeline.size() - 1);
            if (last.processId.equals(id) && last.end == start) {
                last.end = end;
                return;
            }
        }
        timeline.add(new Segment(id, start, end));
    }

    static void calculateMetrics(List<Process> processes) {
        for (Process p : processes) {
            p.turnaroundTime = p.completionTime - p.arrivalTime;
            p.waitingTime = p.turnaroundTime - p.burstTime;
            p.responseTime = p.firstStart - p.arrivalTime;
        }
    }

    static Result fcfs(List<Process> original) {
        List<Process> processes = copyProcesses(original);
        processes.sort(Comparator.comparingInt((Process p) -> p.arrivalTime).thenComparingInt(p -> p.order));
        List<Segment> timeline = new ArrayList<>();
        int time = 0;

        for (Process p : processes) {
            if (time < p.arrivalTime) {
                addSegment(timeline, "IDLE", time, p.arrivalTime);
                time = p.arrivalTime;
            }
            p.firstStart = time;
            time += p.burstTime;
            p.remainingTime = 0;
            p.completionTime = time;
            addSegment(timeline, p.id, p.firstStart, time);
        }
        calculateMetrics(processes);
        return new Result("First Come, First Served (FCFS)", processes, timeline);
    }

    static Result sjf(List<Process> original) {
        List<Process> processes = copyProcesses(original);
        List<Process> completed = new ArrayList<>();
        List<Segment> timeline = new ArrayList<>();
        int time = 0;

        while (completed.size() < processes.size()) {
            Process selected = null;
            for (Process p : processes) {
                if (p.completionTime == 0 && p.arrivalTime <= time) {
                    if (selected == null || p.burstTime < selected.burstTime
                            || (p.burstTime == selected.burstTime && p.arrivalTime < selected.arrivalTime)
                            || (p.burstTime == selected.burstTime && p.arrivalTime == selected.arrivalTime && p.order < selected.order)) {
                        selected = p;
                    }
                }
            }

            if (selected == null) {
                int nextArrival = Integer.MAX_VALUE;
                for (Process p : processes) {
                    if (p.completionTime == 0) {
                        nextArrival = Math.min(nextArrival, p.arrivalTime);
                    }
                }
                addSegment(timeline, "IDLE", time, nextArrival);
                time = nextArrival;
                continue;
            }

            selected.firstStart = time;
            time += selected.burstTime;
            selected.remainingTime = 0;
            selected.completionTime = time;
            addSegment(timeline, selected.id, selected.firstStart, time);
            completed.add(selected);
        }
        calculateMetrics(processes);
        return new Result("Shortest Job First - Non-preemptive (SJF)", processes, timeline);
    }

    static Result srtf(List<Process> original) {
        List<Process> processes = copyProcesses(original);
        List<Segment> timeline = new ArrayList<>();
        int time = 0;
        int completed = 0;

        while (completed < processes.size()) {
            Process selected = null;
            for (Process p : processes) {
                if (p.remainingTime > 0 && p.arrivalTime <= time) {
                    if (selected == null || p.remainingTime < selected.remainingTime
                            || (p.remainingTime == selected.remainingTime && p.arrivalTime < selected.arrivalTime)
                            || (p.remainingTime == selected.remainingTime && p.arrivalTime == selected.arrivalTime && p.order < selected.order)) {
                        selected = p;
                    }
                }
            }

            if (selected == null) {
                addSegment(timeline, "IDLE", time, time + 1);
                time++;
                continue;
            }

            if (selected.firstStart == -1) {
                selected.firstStart = time;
            }

            addSegment(timeline, selected.id, time, time + 1);
            selected.remainingTime--;
            time++;

            if (selected.remainingTime == 0) {
                selected.completionTime = time;
                completed++;
            }
        }
        calculateMetrics(processes);
        return new Result("Shortest Remaining Time First - Preemptive (SRTF)", processes, timeline);
    }

    static Result roundRobin(List<Process> original, int quantum) {
        List<Process> processes = copyProcesses(original);
        processes.sort(Comparator.comparingInt((Process p) -> p.arrivalTime).thenComparingInt(p -> p.order));

        Queue<Process> readyQueue = new LinkedList<>();
        List<Segment> timeline = new ArrayList<>();
        int time = 0;
        int nextProcess = 0;
        int completed = 0;

        while (completed < processes.size()) {
            while (nextProcess < processes.size() && processes.get(nextProcess).arrivalTime <= time) {
                readyQueue.add(processes.get(nextProcess));
                nextProcess++;
            }

            if (readyQueue.isEmpty()) {
                if (nextProcess < processes.size()) {
                    int nextArrival = processes.get(nextProcess).arrivalTime;
                    addSegment(timeline, "IDLE", time, nextArrival);
                    time = nextArrival;
                    continue;
                }
            }

            Process current = readyQueue.poll();
            if (current == null) continue;

            if (current.firstStart == -1) {
                current.firstStart = time;
            }

            int executed = Math.min(quantum, current.remainingTime);
            int start = time;
            time += executed;
            current.remainingTime -= executed;
            addSegment(timeline, current.id, start, time);

            while (nextProcess < processes.size() && processes.get(nextProcess).arrivalTime <= time) {
                readyQueue.add(processes.get(nextProcess));
                nextProcess++;
            }

            if (current.remainingTime > 0) {
                readyQueue.add(current);
            } else {
                current.completionTime = time;
                completed++;
            }
        }
        calculateMetrics(processes);
        return new Result("Round Robin (Quantum = " + quantum + ")", processes, timeline);
    }

    // --- Format Output Methods ---

    static String formatResult(Result result) {
        StringBuilder sb = new StringBuilder();
        sb.append("================================================================================\n");
        sb.append(" ALGORITHM : ").append(result.algorithm).append("\n");
        sb.append("================================================================================\n\n");

        sb.append("+------------+--------+--------+--------+--------+--------+--------+\n");
        sb.append(String.format("| %-10s | %6s | %6s | %6s | %6s | %6s | %6s |\n",
                "Process", "AT", "BT", "CT", "TAT", "WT", "RT"));
        sb.append("+------------+--------+--------+--------+--------+--------+--------+\n");

        double totalTAT = 0, totalWT = 0, totalRT = 0;
        result.processes.sort(Comparator.comparingInt(p -> p.order));
        for (Process p : result.processes) {
            sb.append(String.format("| %-10s | %6d | %6d | %6d | %6d | %6d | %6d |\n",
                    p.id, p.arrivalTime, p.burstTime, p.completionTime,
                    p.turnaroundTime, p.waitingTime, p.responseTime));
            totalTAT += p.turnaroundTime;
            totalWT += p.waitingTime;
            totalRT += p.responseTime;
        }
        sb.append("+------------+--------+--------+--------+--------+--------+--------+\n\n");

        int count = result.processes.size();
        sb.append(String.format("Average Turnaround Time : %.2f\n", totalTAT / count));
        sb.append(String.format("Average Waiting Time    : %.2f\n", totalWT / count));
        sb.append(String.format("Average Response Time   : %.2f\n", totalRT / count));

        return sb.toString();
    }

    static String formatComparison(List<Result> results) {
        StringBuilder sb = new StringBuilder();
        sb.append("=========================================================================================\n");
        sb.append("                                  ALGORITHM COMPARISON                                   \n");
        sb.append("=========================================================================================\n");
        sb.append("+----------------------------------------------------+------------+------------+------------+\n");
        sb.append(String.format("| %-50s | %10s | %10s | %10s |\n",
                "Algorithm", "Avg TAT", "Avg WT", "Avg RT"));
        sb.append("+----------------------------------------------------+------------+------------+------------+\n");

        for (Result r : results) {
            double tat = 0, wt = 0, rt = 0;
            for (Process p : r.processes) {
                tat += p.turnaroundTime;
                wt += p.waitingTime;
                rt += p.responseTime;
            }
            int n = r.processes.size();
            sb.append(String.format("| %-50s | %10.2f | %10.2f | %10.2f |\n",
                    r.algorithm, tat / n, wt / n, rt / n));
        }
        sb.append("+----------------------------------------------------+------------+------------+------------+\n");
        return sb.toString();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new DispatchLab().setVisible(true);
        });
    }
}