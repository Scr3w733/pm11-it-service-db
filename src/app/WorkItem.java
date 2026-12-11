package app;

public class WorkItem {
    public String date;
    public String description;
    public double hours;

    public WorkItem(String date, String description, double hours) {
        this.date = date;
        this.description = description;
        this.hours = hours;
    }
}
