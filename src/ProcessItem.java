public class ProcessItem {
    private final String processId;
    private final int arrivalTime;
    private final int burstTime;
    private final int priority;

    private int remainingTime;
    private int completionTime;
    private int turnaroundTime;
    private int waitingTime;

    public ProcessItem(String processId, int arrivalTime, int burstTime, int priority) {
        this.processId = processId;
        this.arrivalTime = arrivalTime;
        this.burstTime = burstTime;
        this.priority = priority;
        this.remainingTime = burstTime;
    }

    public ProcessItem copy() {
        return new ProcessItem(processId, arrivalTime, burstTime, priority);
    }

    public void finishAt(int finishTime) {
        this.completionTime = finishTime;
        this.turnaroundTime = finishTime - arrivalTime;
        this.waitingTime = this.turnaroundTime - burstTime;
    }

    public String getProcessId() {
        return processId;
    }

    public int getArrivalTime() {
        return arrivalTime;
    }

    public int getBurstTime() {
        return burstTime;
    }

    public int getPriority() {
        return priority;
    }

    public int getRemainingTime() {
        return remainingTime;
    }

    public void setRemainingTime(int remainingTime) {
        this.remainingTime = remainingTime;
    }

    public int getCompletionTime() {
        return completionTime;
    }

    public int getTurnaroundTime() {
        return turnaroundTime;
    }

    public int getWaitingTime() {
        return waitingTime;
    }
}