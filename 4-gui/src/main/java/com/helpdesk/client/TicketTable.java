package com.helpdesk.client;

import com.helpdesk.model.TicketPriority;
import com.helpdesk.model.TicketStatus;
import com.helpdesk.protocol.Category;
import com.helpdesk.protocol.TicketInfo;

import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.table.AbstractTableModel;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** A table of tickets. Click a column title to sort; double-click a row to see all details. */
class TicketTable extends JTable {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final String[] COLUMNS = {"ID", "Type", "Title", "Priority", "Status", "Technician", "Created"};
    private static final Class<?>[] TYPES = {Integer.class, Category.class, String.class, TicketPriority.class,
            TicketStatus.class, Integer.class, String.class};
    private static final int[] WIDTHS = {40, 80, 240, 70, 90, 80, 120};

    private final Model model = new Model();

    TicketTable() {
        setModel(model);
        setAutoCreateRowSorter(true);
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setFillsViewportHeight(true);
        setRowHeight(24);
        for (int i = 0; i < WIDTHS.length; i++) {
            getColumnModel().getColumn(i).setPreferredWidth(WIDTHS[i]);
        }
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && getSelectedTicket() != null) {
                    showDetails(getSelectedTicket());
                }
            }
        });
    }

    /** Shows new data and keeps the same ticket selected. */
    void setTickets(List<TicketInfo> tickets) {
        if (tickets.equals(model.tickets)) {
            return; // nothing changed
        }
        TicketInfo selected = getSelectedTicket();
        model.tickets = tickets;
        model.fireTableDataChanged();
        for (int i = 0; selected != null && i < tickets.size(); i++) {
            if (tickets.get(i).id() == selected.id()) {
                int row = convertRowIndexToView(i);
                setRowSelectionInterval(row, row);
            }
        }
    }

    /** The selected ticket, or null. */
    TicketInfo getSelectedTicket() {
        int row = getSelectedRow();
        return row < 0 ? null : model.tickets.get(convertRowIndexToModel(row)); // the table may be sorted
    }

    private void showDetails(TicketInfo t) {
        boolean hardware = t.category() == Category.HARDWARE;
        JTextArea text = new JTextArea("Title: " + t.title()
                + "\nPriority: " + t.priority()
                + "\nStatus: " + t.status()
                + "\nCreated by user: " + t.createdBy()
                + "\nTechnician: " + (t.technicianId() == null ? "none yet" : t.technicianId())
                + "\n" + (hardware ? "Device: " : "Software: ") + t.item()
                + "\n" + (hardware ? "Location: " : "Version: ") + t.itemInfo()
                + "\n\n" + t.description(), 14, 40);
        text.setEditable(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        JOptionPane.showMessageDialog(this, new JScrollPane(text), "Ticket #" + t.id(), JOptionPane.PLAIN_MESSAGE);
    }

    private static class Model extends AbstractTableModel {
        private List<TicketInfo> tickets = List.of();

        @Override public int getRowCount() { return tickets.size(); }
        @Override public int getColumnCount() { return COLUMNS.length; }
        @Override public String getColumnName(int column) { return COLUMNS[column]; }
        @Override public Class<?> getColumnClass(int column) { return TYPES[column]; }

        @Override
        public Object getValueAt(int row, int column) {
            TicketInfo t = tickets.get(row);
            return switch (column) {
                case 0 -> t.id();
                case 1 -> t.category();
                case 2 -> t.title();
                case 3 -> t.priority();
                case 4 -> t.status();
                case 5 -> t.technicianId();
                default -> t.createdAt().format(DATE);
            };
        }
    }
}
