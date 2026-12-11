package app;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import java.util.stream.Collectors;

public class MainFrame extends JFrame {
    private final DefaultTableModel model;
    private final JTable table;
    private List<Ticket> tickets;
    private final JComboBox<String> statusFilter;
    private final JTextField searchField;
    private final JLabel statusLabel;

    public MainFrame() {
        super("ИС «Учёт заявок ИТ-обслуживания» — Главное окно");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1280, 720);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        setJMenuBar(buildMenu());

        JPanel top = new JPanel(new BorderLayout());
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        toolbar.add(new JLabel("Статус:"));
        statusFilter = new JComboBox<>(new String[]{"Все", "new", "in_progress", "done", "cancelled"});
        toolbar.add(statusFilter);
        toolbar.add(new JLabel("Период с:"));
        JTextField from = new JTextField("01.12.2026", 8); toolbar.add(from);
        toolbar.add(new JLabel("по:"));
        JTextField to = new JTextField("14.12.2026", 8); toolbar.add(to);
        toolbar.add(new JLabel("Поиск:"));
        searchField = new JTextField(24);
        toolbar.add(searchField);
        JButton btnFind = new JButton("Найти");
        JButton btnNew = new JButton("+ Новая заявка");
        JButton btnOpen = new JButton("Открыть карточку");
        JButton btnRefresh = new JButton("Обновить");
        toolbar.add(btnFind); toolbar.add(btnNew); toolbar.add(btnOpen); toolbar.add(btnRefresh);

        top.add(toolbar, BorderLayout.CENTER);
        top.add(new JLabel("  Пользователь: operator (db_operator)   |   БД: it_service_db@localhost  "), BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        String[] cols = {"№", "Дата создания", "Оборудование", "Инв. №", "Заявитель", "Техник", "Приоритет", "Статус", "Проблема"};
        model = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        table.setRowHeight(24);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(0).setPreferredWidth(40);
        table.getColumnModel().getColumn(1).setPreferredWidth(120);
        table.getColumnModel().getColumn(2).setPreferredWidth(170);
        table.getColumnModel().getColumn(3).setPreferredWidth(90);
        table.getColumnModel().getColumn(4).setPreferredWidth(150);
        table.getColumnModel().getColumn(5).setPreferredWidth(130);
        table.getColumnModel().getColumn(6).setPreferredWidth(80);
        table.getColumnModel().getColumn(7).setPreferredWidth(90);
        table.getColumnModel().getColumn(8).setPreferredWidth(280);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createTitledBorder("Список заявок на техническое обслуживание"));
        add(scroll, BorderLayout.CENTER);

        statusLabel = new JLabel(" Записей: 0");
        statusLabel.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        add(statusLabel, BorderLayout.SOUTH);

        btnRefresh.addActionListener(e -> loadData());
        btnFind.addActionListener(e -> applyFilter());
        btnOpen.addActionListener(e -> openSelected());
        btnNew.addActionListener(e -> createNew());
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) openSelected();
            }
        });

        loadData();
    }

    private JMenuBar buildMenu() {
        JMenuBar mb = new JMenuBar();
        JMenu mRef = new JMenu("Справочники");
        mRef.add(new JMenuItem("Отделы"));
        mRef.add(new JMenuItem("Сотрудники"));
        mRef.add(new JMenuItem("Оборудование"));
        mRef.add(new JMenuItem("Техники"));
        JMenu mTickets = new JMenu("Заявки");
        JMenuItem miList = new JMenuItem("Список заявок");
        JMenuItem miNew = new JMenuItem("Новая заявка");
        mTickets.add(miList);
        mTickets.add(miNew);
        JMenu mReports = new JMenu("Отчёты");
        JMenuItem rep1 = new JMenuItem("Заявки за период");
        JMenuItem rep2 = new JMenuItem("Загрузка техников");
        JMenuItem rep3 = new JMenuItem("Статистика по статусам");
        mReports.add(rep1); mReports.add(rep2); mReports.add(rep3);
        JMenu mAdmin = new JMenu("Администрирование");
        mAdmin.add(new JMenuItem("Пользователи"));
        mAdmin.add(new JMenuItem("Роли"));
        mAdmin.add(new JMenuItem("Резервная копия"));
        mb.add(mRef); mb.add(mTickets); mb.add(mReports); mb.add(mAdmin);

        miList.addActionListener(e -> loadData());
        miNew.addActionListener(e -> createNew());
        rep1.addActionListener(e -> JOptionPane.showMessageDialog(this,
                "Отчёт «Заявки за период» формируется SQL-запросом к представлению v_tickets_report.\nПериод: 01.12.2026–14.12.2026 (см. Приложение Б).",
                "Отчёт", JOptionPane.INFORMATION_MESSAGE));
        rep2.addActionListener(e -> showReport());
        rep3.addActionListener(e -> {
            long open = tickets.stream().filter(t -> t.status.equals("new")).count();
            long prog = tickets.stream().filter(t -> t.status.equals("in_progress")).count();
            long done = tickets.stream().filter(t -> t.status.equals("done")).count();
            long cancel = tickets.stream().filter(t -> t.status.equals("cancelled")).count();
            JOptionPane.showMessageDialog(this,
                    "Новых: " + open + "\nВ работе: " + prog + "\nВыполнено: " + done + "\nОтменено: " + cancel,
                    "Статистика по статусам", JOptionPane.INFORMATION_MESSAGE);
        });
        return mb;
    }

    private void loadData() {
        tickets = Database.loadTickets();
        applyFilter();
    }

    private void applyFilter() {
        String st = String.valueOf(statusFilter.getSelectedItem());
        String q = searchField.getText().trim().toLowerCase();
        List<Ticket> filtered = tickets.stream().filter(t -> {
            boolean okStatus = "Все".equals(st) || t.status.equals(st);
            boolean okQuery = q.isEmpty() || (t.employee + " " + t.inventoryNo + " " + t.problem + " " + t.equipment).toLowerCase().contains(q);
            return okStatus && okQuery;
        }).collect(Collectors.toList());

        model.setRowCount(0);
        for (Ticket t : filtered) {
            model.addRow(new Object[]{t.id, t.createdAt, t.equipment, t.inventoryNo, t.employee, t.technician, t.priority, t.status, t.problem});
        }
        long open = filtered.stream().filter(t -> t.status.equals("new")).count();
        long prog = filtered.stream().filter(t -> t.status.equals("in_progress")).count();
        long done = filtered.stream().filter(t -> t.status.equals("done")).count();
        long cancel = filtered.stream().filter(t -> t.status.equals("cancelled")).count();
        statusLabel.setText(" Записей: " + filtered.size() + " | Новых: " + open + " | В работе: " + prog + " | Выполнено: " + done + " | Отменено: " + cancel);
    }

    private void openSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Выберите заявку в таблице.", "Внимание", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int id = (int) model.getValueAt(row, 0);
        Ticket ticket = tickets.stream().filter(t -> t.id == id).findFirst().orElse(null);
        if (ticket == null) return;
        TicketForm form = new TicketForm(this, ticket);
        form.setVisible(true);
        applyFilter();
    }

    private void createNew() {
        int nextId = tickets.stream().mapToInt(t -> t.id).max().orElse(0) + 1;
        Ticket t = new Ticket(nextId, "14.12.2026 18:45", "Новое оборудование", "INV-00000", "Сотрудник", "—", "medium", "new", "");
        TicketForm form = new TicketForm(this, t);
        form.setVisible(true);
        // add to local list for demo mode / current session
        if (t.problem != null && !t.problem.trim().isEmpty()) {
            tickets.add(0, t);
            applyFilter();
        }
    }

    private void showReport() {
        String[] cols = {"Техник", "Назначено заявок", "Суммарно часов"};
        DefaultTableModel rm = new DefaultTableModel(cols, 0);
        for (String[] r : Database.loadTechnicianReport()) rm.addRow(r);
        JTable rt = new JTable(rm);
        rt.setRowHeight(24);
        JScrollPane sp = new JScrollPane(rt);
        sp.setPreferredSize(new Dimension(520, 180));
        JOptionPane.showMessageDialog(this, sp, "Отчёт: загрузка техников за период", JOptionPane.PLAIN_MESSAGE);
    }
}
