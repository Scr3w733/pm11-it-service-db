package app;

public class Ticket {
    public int id;
    public String createdAt;
    public String equipment;
    public String inventoryNo;
    public String employee;
    public String technician;
    public String priority;
    public String status;
    public String problem;

    public Ticket(int id, String createdAt, String equipment, String inventoryNo, String employee,
                  String technician, String priority, String status, String problem) {
        this.id = id;
        this.createdAt = createdAt;
        this.equipment = equipment;
        this.inventoryNo = inventoryNo;
        this.employee = employee;
        this.technician = technician;
        this.priority = priority;
        this.status = status;
        this.problem = problem;
    }
}
