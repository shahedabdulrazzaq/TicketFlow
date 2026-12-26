package com.helpdesk.client;

import com.helpdesk.model.TicketStatus;
import com.helpdesk.protocol.Command;
import com.helpdesk.protocol.Request;
import com.helpdesk.protocol.TicketInfo;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;

/** Window for technicians: claim open tickets and move your own tickets forward. */
class TechnicianFrame extends TicketFrame {
    private final TicketTable openTable = new TicketTable();
    private final TicketTable myTable = new TicketTable();
    private final JButton claimButton = new JButton("Claim selected");
    private final JButton claimNextButton = new JButton("Claim oldest");
    private final JButton startButton = new JButton("Start work");
    private final JButton resolveButton = new JButton("Mark resolved");
    private final JButton closeButton = new JButton("Close ticket");
    private final JButton reopenButton = new JButton("Reopen");

    TechnicianFrame(String welcome, ClientConnection connection) {
        super("Technician", welcome, connection);
        claimButton.addActionListener(e -> claimSelected());
        claimNextButton.addActionListener(e -> claimNext());
        startButton.addActionListener(e -> changeStatus(TicketStatus.IN_PROGRESS));
        resolveButton.addActionListener(e -> changeStatus(TicketStatus.RESOLVED));
        closeButton.addActionListener(e -> changeStatus(TicketStatus.CLOSED));
        reopenButton.addActionListener(e -> changeStatus(TicketStatus.IN_PROGRESS));
        openTable.getSelectionModel().addListSelectionListener(e -> updateButtons());
        myTable.getSelectionModel().addListSelectionListener(e -> updateButtons());

        JPanel tables = new JPanel(new GridLayout(2, 1, 8, 8));
        tables.add(section("Open tickets (double-click for details)", openTable, claimButton, claimNextButton));
        tables.add(section("My tickets", myTable, startButton, resolveButton, closeButton, reopenButton));
        getContentPane().add(tables, BorderLayout.CENTER);
    }

    private static JPanel section(String title, TicketTable table, JButton... buttons) {
        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        for (JButton button : buttons) {
            buttonRow.add(button);
        }
        JScrollPane scroll = new JScrollPane(table);
        scroll.setPreferredSize(new Dimension(760, 180));
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder(title));
        panel.add(scroll, BorderLayout.CENTER);
        panel.add(buttonRow, BorderLayout.SOUTH);
        return panel;
    }

    private void claimSelected() {
        sendAction(Request.claimTicket(openTable.getSelectedTicket().id()),
                response -> showStatus("You claimed ticket #" + response.tickets().get(0).id() + "."));
    }

    private void claimNext() {
        sendAction(Request.of(Command.CLAIM_NEXT), response -> showStatus(response.tickets().isEmpty()
                ? response.message()
                : "You claimed ticket #" + response.tickets().get(0).id() + "."));
    }

    private void changeStatus(TicketStatus status) {
        int id = myTable.getSelectedTicket().id();
        sendAction(Request.updateStatus(id, status), response -> showStatus("Ticket #" + id + " is now " + status + "."));
    }

    @Override
    void refresh() {
        sendQuietly(Request.of(Command.LIST_OPEN), response -> openTable.setTickets(response.tickets()));
        sendQuietly(Request.of(Command.MY_TICKETS), response -> myTable.setTickets(response.tickets()));
    }

    @Override
    void updateButtons() {
        TicketInfo mine = myTable.getSelectedTicket();
        TicketStatus status = mine == null ? null : mine.status();
        claimButton.setEnabled(!isBusy() && openTable.getSelectedTicket() != null);
        claimNextButton.setEnabled(!isBusy());
        startButton.setEnabled(!isBusy() && status == TicketStatus.ASSIGNED);
        resolveButton.setEnabled(!isBusy() && status == TicketStatus.IN_PROGRESS);
        closeButton.setEnabled(!isBusy() && status == TicketStatus.RESOLVED);
        reopenButton.setEnabled(!isBusy() && status == TicketStatus.RESOLVED);
    }
}
