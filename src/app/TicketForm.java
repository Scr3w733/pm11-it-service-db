package app;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class TicketForm extends JDialog {
    private final Ticket ticket;
    private final DefaultTableModel worksModel;

    public TicketForm(Frame owner, Ticket ticket) {
        super(owner, "Карточка заявки №" + ticket.id, true);
        this.ticket = ticket;
        setSize(820, 560);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout(8, 8));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(10, 10, 5, 10));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.fill = GridBagConstraints.HORIZONTAL;

        JComboBox<String> cbEquipment = new JComboBox<>(new String[]{
                ticket.equipment + " (" + ticket.inventoryNo + ")",
                "Монитор Samsung 24\" (INV-00125)",
                "Принтер HP LaserJet (INV-00118)",
                "ПК Dell OptiPlex (INV-00102)"
        });
        JComboBox<String> cbEmployee = new JComboBox<>(new String[]{
                ticket.employee, "Смирнов А. В.", "Кузнецова Е. П.", "Орлов Д. И.", "Петров С. Н."
        });
        JComboBox<String> cbTechnician = new JComboBox<>(new String[]{
                ticket.technician, "Федоров И. С.", "Громов П. А.", "Белова К. Д.", "—"
        });
        JComboBox<String> cbStatus = new JComboBox<>(new String[]{"new", "in_progress", "done", "cancelled"});
        cbStatus.setSelectedItem(ticket.status);
        JComboBox<String> cbPriority = new JComboBox<>(new String[]{"low", "medium", "high"});
        cbPriority.setSelectedItem(ticket.priority);
        JTextField tfDate = new JTextField(ticket.createdAt);
        tfDate.setEditable(false);
        JTextArea taProblem = new JTextArea(ticket.problem, 4, 40);
        taProblem.setLineWrap(true);
        taProblem.setWrapStyleWord(true);

        int row = 0;
        addRow(form, c, row++, "Оборудование:", cbEquipment, "Статус:", cbStatus);
        addRow(form, c, row++, "Заявитель:", cbEmployee, "Приоритет:", cbPriority);
        addRow(form, c, row++, "Техник:", cbTechnician, "Дата создания:", tfDate);

        c.gridx = 0; c.gridy = row; c.weightx = 0;
        form.add(new JLabel("Описание проблемы:"), c);
        c.gridx = 1; c.gridy = row; c.gridwidth = 3; c.weightx = 1;
        form.add(new JScrollPane(taProblem), c);

        add(form, BorderLayout.NORTH);

        worksModel = new DefaultTableModel(new Object[]{"Дата", "Описание работы", "Часы"}, 0) {
            public boolean isCellEditable(int r, int col) { return false; }
        };
        JTable worksTable = new JTable(worksModel);
        worksTable.setRowHeight(22);
        worksTable.getColumnModel().getColumn(0).setPreferredWidth(120);
        worksTable.getColumnModel().getColumn(1).setPreferredWidth(420);
        worksTable.getColumnModel().getColumn(2).setPreferredWidth(60);
        loadWorks();

        JPanel center = new JPanel(new BorderLayout(5, 5));
        center.setBorder(BorderFactory.createTitledBorder("Журнал работ по заявке"));
        center.add(new JScrollPane(worksTable), BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton btnAddWork = new JButton("Добавить работу");
        JButton btnSave = new JButton("Сохранить");
        JButton btnCloseTicket = new JButton("Закрыть заявку");
        JButton btnPrint = new JButton("Печать");
        JButton btnClose = new JButton("Закрыть");

        btnAddWork.addActionListener(e -> {
            String desc = JOptionPane.showInputDialog(this, "Описание выполненной работы:");
            if (desc != null && !desc.trim().isEmpty()) {
                String hours = JOptionPane.showInputDialog(this, "Затрачено часов:", "1.0");
                worksModel.addRow(new Object[]{"14.12.2026 18:30", desc.trim(), hours == null ? "1.0" : hours});
            }
        });
        btnSave.addActionListener(e -> {
            ticket.status = String.valueOf(cbStatus.getSelectedItem());
            ticket.priority = String.valueOf(cbPriority.getSelectedItem());
            ticket.technician = String.valueOf(cbTechnician.getSelectedItem());
            ticket.problem = taProblem.getText();
            JOptionPane.showMessageDialog(this, "Заявка №" + ticket.id + " сохранена.", "Сохранение", JOptionPane.INFORMATION_MESSAGE);
        });
        btnCloseTicket.addActionListener(e -> {
            cbStatus.setSelectedItem("done");
            ticket.status = "done";
            JOptionPane.showMessageDialog(this, "Заявка №" + ticket.id + " переведена в статус 'done'.\nДата закрытия проставлена триггером (в БД).", "Статус", JOptionPane.INFORMATION_MESSAGE);
        });
        btnPrint.addActionListener(e -> JOptionPane.showMessageDialog(this, "Сформирована печатная форма заявки №" + ticket.id + ".", "Печать", JOptionPane.INFORMATION_MESSAGE));
        btnClose.addActionListener(e -> dispose());

        buttons.add(btnAddWork);
        buttons.add(btnSave);
        buttons.add(btnCloseTicket);
        buttons.add(btnPrint);
        buttons.add(btnClose);
        add(buttons, BorderLayout.SOUTH);
    }

    private void addRow(JPanel form, GridBagConstraints c, int row, String l1, JComponent f1, String l2, JComponent f2) {
        c.gridwidth = 1;
        c.gridy = row;
        c.gridx = 0; c.weightx = 0; form.add(new JLabel(l1), c);
        c.gridx = 1; c.weightx = 1; form.add(f1, c);
        c.gridx = 2; c.weightx = 0; form.add(new JLabel(l2), c);
        c.gridx = 3; c.weightx = 1; form.add(f2, c);
    }

    private void loadWorks() {
        List<WorkItem> works = Database.demoWorks(ticket.id);
        for (WorkItem w : works) {
            worksModel.addRow(new Object[]{w.date, w.description, w.hours});
        }
    }
}
