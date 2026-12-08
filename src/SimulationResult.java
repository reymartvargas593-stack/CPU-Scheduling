import java.util.List;

public class SimulationResult {
    private final String algorithmName;
    private final List<ProcessItem> processes;
    private final List<GanttBlock> ganttBlocks;
    private final List<String> executionOrder;
    private final double averageTurnaroundTime;
    private final double averageWaitingTime;
    private final String computationSteps;

    public SimulationResult(
            String algorithmName,
            List<ProcessItem> processes,
            List<GanttBlock> ganttBlocks,
            List<String> executionOrder,
            double averageTurnaroundTime,
            double averageWaitingTime,
            String computationSteps) {
        this.algorithmName = algorithmName;
        this.processes = processes;
        this.ganttBlocks = ganttBlocks;
        this.executionOrder = executionOrder;
        this.averageTurnaroundTime = averageTurnaroundTime;
        this.averageWaitingTime = averageWaitingTime;
        this.computationSteps = computationSteps;
    }

    public double getCpuUtilizationPercent() {
        if (ganttBlocks.isEmpty()) {
            return 0.0;
        }
        int totalTime = ganttBlocks.get(ganttBlocks.size() - 1).getEndTime();
        if (totalTime <= 0) {
            return 0.0;
        }
        int activeTime = 0;
        for (GanttBlock block : ganttBlocks) {
            if (!block.isIdle()) {
                activeTime += block.getDuration();
            }
        }
        return (activeTime * 100.0) / totalTime;
    }

    public String getAlgorithmName() {
        return algorithmName;
    }

    public List<ProcessItem> getProcesses() {
        return processes;
    }

    public List<GanttBlock> getGanttBlocks() {
        return ganttBlocks;
    }

    public List<String> getExecutionOrder() {
        return executionOrder;
    }

    public double getAverageTurnaroundTime() {
        return averageTurnaroundTime;
    }

    public double getAverageWaitingTime() {
        return averageWaitingTime;
    }

    public String getComputationSteps() {
        return computationSteps;
    }
}