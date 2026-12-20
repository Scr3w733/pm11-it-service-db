package app;

import java.sql.*;
import java.util.*;

public class Database {
    // PostgreSQL connection settings (used when DB is available)
    public static String URL = "jdbc:postgresql://localhost:5432/it_service_db";
    public static String USER = "db_operator";
    public static String PASSWORD = "Oper_123";

    public static Connection connect() throws Exception {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    public static List<Ticket> loadTickets() {
        List<Ticket> list = new ArrayList<>();
        try (Connection c = connect()) {
            String sql = "SELECT t.ticket_id, to_char(t.created_at,'DD.MM.YYYY HH24:MI') as created_at, " +
                    "eq.model as equipment, eq.inventory_no, e.full_name as employee, " +
                    "COALESCE(tech.full_name,'—') as technician, t.priority, t.status, t.problem " +
                    "FROM tickets t " +
                    "JOIN employees e ON e.employee_id=t.employee_id " +
                    "JOIN equipment eq ON eq.equipment_id=t.equipment_id " +
                    "LEFT JOIN technicians tech ON tech.technician_id=t.technician_id " +
                    "ORDER BY t.created_at DESC";
            try (PreparedStatement ps = c.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Ticket(
                            rs.getInt("ticket_id"),
                            rs.getString("created_at"),
                            rs.getString("equipment"),
                            rs.getString("inventory_no"),
                            rs.getString("employee"),
                            rs.getString("technician"),
                            rs.getString("priority"),
                            rs.getString("status"),
                            rs.getString("problem")
                    ));
                }
            }
            return list;
        } catch (Exception ex) {
            // Demo fallback when PostgreSQL is not available
            return demoTickets();
        }
    }

    public static List<Ticket> demoTickets() {
        List<Ticket> list = new ArrayList<>();
        list.add(new Ticket(15, "14.12.2026 10:22", "Монитор Samsung 24\"", "INV-00125", "Смирнов А. В.", "—", "high", "new", "Не включается монитор"));
        list.add(new Ticket(14, "13.12.2026 16:05", "Принтер HP LaserJet", "INV-00118", "Кузнецова Е. П.", "Федоров И. С.", "medium", "in_progress", "Ошибка при печати, замятие бумаги"));
        list.add(new Ticket(13, "13.12.2026 09:47", "Принтер Kyocera", "INV-00107", "Орлов Д. И.", "Федоров И. С.", "low", "done", "Замена картриджа"));
        list.add(new Ticket(12, "12.12.2026 14:18", "ПК Dell OptiPlex", "INV-00102", "Васильева М. А.", "Громов П. А.", "high", "done", "Синий экран при запуске ОС"));
        list.add(new Ticket(11, "12.12.2026 11:03", "Системный блок Lenovo", "INV-00111", "Петров С. Н.", "Громов П. А.", "medium", "in_progress", "Не работает сетевой порт"));
        list.add(new Ticket(10, "11.12.2026 15:30", "Ноутбук Acer TravelMate", "INV-00123", "Иванова О. С.", "Федоров И. С.", "medium", "done", "Переустановка ПО"));
        list.add(new Ticket(9, "11.12.2026 09:12", "Мышь Logitech", "INV-00105", "Соколов Н. Р.", "—", "low", "cancelled", "Запрос на замену мыши"));
        list.add(new Ticket(8, "10.12.2026 13:55", "Ноутбук HP ProBook", "INV-00119", "Морозова Т. В.", "Громов П. А.", "high", "done", "Ноутбук не подключается к Wi-Fi"));
        return list;
    }

    // DML-операции производственной практики: изменения сохраняются в PostgreSQL.
    // Методы возвращают false, если сервер БД недоступен (демо-режим).

    public static boolean updateTicket(Ticket t) {
        String sql = "UPDATE tickets SET status = ?, priority = ?, problem = ?, " +
                "technician_id = (SELECT technician_id FROM technicians WHERE full_name = ?) " +
                "WHERE ticket_id = ?";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, t.status);
            ps.setString(2, t.priority);
            ps.setString(3, t.problem);
            ps.setString(4, "—".equals(t.technician) ? null : t.technician);
            ps.setInt(5, t.id);
            return ps.executeUpdate() > 0;
        } catch (Exception ex) {
            return false;
        }
    }

    public static boolean closeTicket(int ticketId) {
        String sql = "UPDATE tickets SET status = 'done' WHERE ticket_id = ?";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, ticketId);
            return ps.executeUpdate() > 0;
        } catch (Exception ex) {
            return false;
        }
    }

    public static boolean addWork(int ticketId, String description, double hours) {
        String sql = "INSERT INTO ticket_works (ticket_id, description, hours_spent) VALUES (?, ?, ?)";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, ticketId);
            ps.setString(2, description);
            ps.setDouble(3, hours);
            return ps.executeUpdate() > 0;
        } catch (Exception ex) {
            return false;
        }
    }

    public static List<WorkItem> demoWorks(int ticketId) {
        List<WorkItem> list = new ArrayList<>();
        if (ticketId == 14) {
            list.add(new WorkItem("13.12.2026 16:20", "Диагностика принтера, проверка лотка подачи бумаги", 0.5));
            list.add(new WorkItem("14.12.2026 09:30", "Очистка роликов захвата, тестовая печать", 1.0));
        } else if (ticketId == 12) {
            list.add(new WorkItem("12.12.2026 14:40", "Диагностика ОЗУ, проверка диска", 1.5));
            list.add(new WorkItem("12.12.2026 16:10", "Переустановка драйвера, проверка системы", 1.0));
        } else if (ticketId == 10) {
            list.add(new WorkItem("11.12.2026 15:45", "Резервное копирование данных пользователя", 0.5));
            list.add(new WorkItem("11.12.2026 16:30", "Переустановка ПО, установка обновлений", 2.0));
        } else {
            list.add(new WorkItem("—", "Работы пока не зафиксированы", 0.0));
        }
        return list;
    }

    public static List<String[]> loadTechnicianReport() {
        List<String[]> rows = new ArrayList<>();
        try (Connection c = connect()) {
            String sql = "SELECT tech.full_name, COUNT(DISTINCT t.ticket_id) AS tickets_count, " +
                    "COALESCE(SUM(w.hours_spent),0) AS total_hours " +
                    "FROM technicians tech " +
                    "LEFT JOIN tickets t ON t.technician_id = tech.technician_id " +
                    "LEFT JOIN ticket_works w ON w.ticket_id = t.ticket_id " +
                    "GROUP BY tech.full_name ORDER BY tickets_count DESC";
            try (PreparedStatement ps = c.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new String[]{rs.getString(1), String.valueOf(rs.getInt(2)), String.valueOf(rs.getDouble(3))});
                }
            }
            return rows;
        } catch (Exception ex) {
            rows.add(new String[]{"Федоров И. С.", "6", "18.0"});
            rows.add(new String[]{"Громов П. А.", "7", "21.5"});
            rows.add(new String[]{"Белова К. Д.", "2", "3.0"});
            return rows;
        }
    }
}
