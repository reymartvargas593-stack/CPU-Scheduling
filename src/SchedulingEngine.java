import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;

public class SchedulingEngine {

    public enum Algorithm {
        FCFS("First Come First Serve (FCFS)"),
        SJF("Shortest Job First (SJF - Non-Preemptive)"),
        RR("Round Robin (RR)"),
        PRIORITY("Priority Scheduling (Non-Preemptive)");

        private final String displayName;

        Algorithm(String displayName) {
            this.displayName = displayName;
        }

        @Override
        public String toString() {
            return displayName;
        }
    }

    public static SimulationResult simulate(Algorithm algorithm, List<ProcessItem> inputProcesses, int timeQuantum) {
        List<ProcessItem> processes = new ArrayList<>();
        for (ProcessItem item : inputProcesses) {
            processes.add(item.copy());
        }

        List<GanttBlock> ganttBlocks = new ArrayList<>();
        List<String> executionOrder = new ArrayList<>();
        StringBuilder traceLog = new StringBuilder();

        traceLog.append("=== ").append(algorithm).append(" ===\n");
        if (algorithm == Algorithm.RR) {
            traceLog.append("Time Quantum: ").append(timeQuantum).append(" ms\n\n");
            runRoundRobin(processes, timeQuantum, ganttBlocks, executionOrder, traceLog);
        } else {
            traceLog.append(getRuleDescription(algorithm)).append("\n\n");
            runNonPreemptive(algorithm, processes, ganttBlocks, executionOrder, traceLog);
        }

        return buildSummary(algorithm.toString(), processes, ganttBlocks, executionOrder, traceLog);
    }

    private static String getRuleDescription(Algorithm algorithm) {
        if (algorithm == Algorithm.FCFS) {
            return "Rule: Process with earliest Arrival Time executes first.";
        }
        if (algorithm == Algorithm.SJF) {
            return "Rule: Arrived process with shortest Burst Time executes first.";
        }
        return "Rule: Arrived process with highest priority (lowest number) executes first.";
    }

    private static void runNonPreemptive(
            Algorithm algorithm,
            List<ProcessItem> processes,
            List<GanttBlock> ganttBlocks,
            List<String> executionOrder,
            StringBuilder traceLog) {

        List<ProcessItem> pending = new ArrayList<>(processes);
        int currentTime = 0;

        while (!pending.isEmpty()) {
            List<ProcessItem> ready = getArrivedProcesses(pending, currentTime);

            if (ready.isEmpty()) {
                int nextArrival = findEarliestArrival(pending);
                ganttBlocks.add(new GanttBlock("IDLE", currentTime, nextArrival, true));
                traceLog.append(String.format("[t = %d -> %d] CPU IDLE (no process arrived yet)%n",
                        currentTime, nextArrival));
                currentTime = nextArrival;
                continue;
            }

            ProcessItem chosen = pickNextProcess(algorithm, ready);
            int startTime = currentTime;
            int finishTime = startTime + chosen.getBurstTime();

            chosen.finishAt(finishTime);
            ganttBlocks.add(new GanttBlock(chosen.getProcessId(), startTime, finishTime, false));
            executionOrder.add(chosen.getProcessId());

            traceLog.append(formatNonPreemptiveStep(algorithm, chosen, startTime, finishTime));

            pending.remove(chosen);
            currentTime = finishTime;
        }
    }

    private static void runRoundRobin(
            List<ProcessItem> processes,
            int timeQuantum,
            List<GanttBlock> ganttBlocks,
            List<String> executionOrder,
            StringBuilder traceLog) {

        List<ProcessItem> notArrived = new ArrayList<>(processes);
        notArrived.sort(Comparator.comparingInt(ProcessItem::getArrivalTime));

        Deque<ProcessItem> readyQueue = new ArrayDeque<>();
        int currentTime = 0;

        while (!notArrived.isEmpty() || !readyQueue.isEmpty()) {
            enqueueArrivals(notArrived, readyQueue, currentTime);

            if (readyQueue.isEmpty()) {
                int nextArrival = notArrived.get(0).getArrivalTime();
                ganttBlocks.add(new GanttBlock("IDLE", currentTime, nextArrival, true));
                traceLog.append(String.format("[t = %d -> %d] CPU IDLE%n", currentTime, nextArrival));
                currentTime = nextArrival;
                enqueueArrivals(notArrived, readyQueue, currentTime);
            }

            ProcessItem current = readyQueue.poll();
            int startTime = currentTime;
            int runSlice = Math.min(timeQuantum, current.getRemainingTime());
            int endTime = startTime + runSlice;

            current.setRemainingTime(current.getRemainingTime() - runSlice);
            ganttBlocks.add(new GanttBlock(current.getProcessId(), startTime, endTime, false));
            executionOrder.add(current.getProcessId());

            traceLog.append(String.format("[t = %d -> %d] %s runs for %d ms (Remaining = %d ms)%n",
                    startTime, endTime, current.getProcessId(), runSlice, current.getRemainingTime()));

            currentTime = endTime;
            enqueueArrivals(notArrived, readyQueue, currentTime);

            if (current.getRemainingTime() > 0) {
                readyQueue.offer(current);
            } else {
                current.finishAt(currentTime);
                traceLog.append(String.format("    -> %s completed at t = %d (TAT = %d, WT = %d)%n",
                        current.getProcessId(), current.getCompletionTime(),
                        current.getTurnaroundTime(), current.getWaitingTime()));
            }
        }
    }

    private static List<ProcessItem> getArrivedProcesses(List<ProcessItem> pending, int currentTime) {
        List<ProcessItem> ready = new ArrayList<>();
        for (ProcessItem process : pending) {
            if (process.getArrivalTime() <= currentTime) {
                ready.add(process);
            }
        }
        return ready;
    }

    private static int findEarliestArrival(List<ProcessItem> pending) {
        int earliest = Integer.MAX_VALUE;
        for (ProcessItem process : pending) {
            earliest = Math.min(earliest, process.getArrivalTime());
        }
        return earliest;
    }

    private static ProcessItem pickNextProcess(Algorithm algorithm, List<ProcessItem> ready) {
        Comparator<ProcessItem> rule;
        if (algorithm == Algorithm.FCFS) {
            rule = Comparator.comparingInt(ProcessItem::getArrivalTime);
        } else if (algorithm == Algorithm.SJF) {
            rule = Comparator.comparingInt(ProcessItem::getBurstTime)
                    .thenComparingInt(ProcessItem::getArrivalTime);
        } else {
            rule = Comparator.comparingInt(ProcessItem::getPriority)
                    .thenComparingInt(ProcessItem::getArrivalTime);
        }
        return ready.stream().min(rule).orElse(ready.get(0));
    }

    private static String formatNonPreemptiveStep(
            Algorithm algorithm, ProcessItem process, int startTime, int finishTime) {
        if (algorithm == Algorithm.PRIORITY) {
            return String.format("[t = %d -> %d] %s executes (AT=%d, BT=%d, Priority=%d) -> CT=%d, TAT=%d, WT=%d%n",
                    startTime, finishTime, process.getProcessId(),
                    process.getArrivalTime(), process.getBurstTime(), process.getPriority(),
                    process.getCompletionTime(), process.getTurnaroundTime(), process.getWaitingTime());
        }
        return String.format("[t = %d -> %d] %s executes (AT=%d, BT=%d) -> CT=%d, TAT=%d, WT=%d%n",
                startTime, finishTime, process.getProcessId(),
                process.getArrivalTime(), process.getBurstTime(),
                process.getCompletionTime(), process.getTurnaroundTime(), process.getWaitingTime());
    }

    private static void enqueueArrivals(
            List<ProcessItem> notArrived, Deque<ProcessItem> readyQueue, int upToTime) {
        while (!notArrived.isEmpty() && notArrived.get(0).getArrivalTime() <= upToTime) {
            readyQueue.offer(notArrived.remove(0));
        }
    }

    private static SimulationResult buildSummary(
            String algorithmName,
            List<ProcessItem> processes,
            List<GanttBlock> ganttBlocks,
            List<String> executionOrder,
            StringBuilder traceLog) {

        double totalTurnaround = 0;
        double totalWaiting = 0;

        traceLog.append("\n--- Per-Process Formulas ---\n");
        for (ProcessItem process : processes) {
            totalTurnaround += process.getTurnaroundTime();
            totalWaiting += process.getWaitingTime();
            traceLog.append(String.format("%s: TAT = CT (%d) - AT (%d) = %d | WT = TAT (%d) - BT (%d) = %d%n",
                    process.getProcessId(),
                    process.getCompletionTime(), process.getArrivalTime(), process.getTurnaroundTime(),
                    process.getTurnaroundTime(), process.getBurstTime(), process.getWaitingTime()));
        }

        int count = processes.size();
        double avgTurnaround = count == 0 ? 0.0 : totalTurnaround / count;
        double avgWaiting = count == 0 ? 0.0 : totalWaiting / count;

        traceLog.append(String.format("%nAverage Turnaround Time = %.2f / %d = %.2f ms%n",
                totalTurnaround, count, avgTurnaround));
        traceLog.append(String.format("Average Waiting Time    = %.2f / %d = %.2f ms%n",
                totalWaiting, count, avgWaiting));

        return new SimulationResult(
                algorithmName,
                processes,
                ganttBlocks,
                executionOrder,
                avgTurnaround,
                avgWaiting,
                traceLog.toString());
    }
}