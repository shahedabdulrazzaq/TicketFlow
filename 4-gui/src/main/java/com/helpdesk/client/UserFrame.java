package com.helpdesk.client;

import com.helpdesk.model.TicketPriority;
import com.helpdesk.protocol.Category;
import com.helpdesk.protocol.Command;
import com.helpdesk.protocol.Request;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/** Window for students and employees: open a ticket and follow your own tickets. */
class UserFrame extends TicketFrame {
    private final JComboBox<Category> categoryBox = new JComboBox<>(Category.values());
    private final JComboBox<TicketPriority> priorityBox = new JComboBox<>(TicketPriority.values());
    private final JTextField titleField = new JTextField(20);
    private final JLabel itemLabel = new JLabel();
    private final JTextField itemField = new JTextField(20);
    private final JLabel itemInfoLabel = new JLabel();
    private final JTextField itemInfoField = new JTextField(20);
    private final JTextArea descriptionArea = new JTextArea(6, 20);
    private final JButton createButton = new JButton("Create ticket");
    private final TicketTable table = new TicketTable();

    UserFrame(String welcome, ClientConnection connection) {
        super("My tickets", welcome, connection);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        priorityBox.setSelectedItem(TicketPriority.MEDIUM);
        categoryBox.addActionListener(e -> updateLabels());
        createButton.addActionListener(e -> createTicket());
        updateLabels();

        JPanel form = new JPanel(new GridBagLayout());
        addRow(form, 0, new JLabel("Type:"), categoryBox);
        addRow(form, 1, new JLabel("Priority:"), priorityBox);
        addRow(form, 2, new JLabel("Title:"), titleField);
        addRow(form, 3, itemLabel, itemField);
        addRow(form, 4, itemInfoLabel, itemInfoField);
        addRow(form, 5, new JLabel("Description:"), new JScrollPane(descriptionArea));
        addRow(form, 6, new JLabel(), createButton);

        JPanel left = new JPanel(new BorderLayout()); // keeps the form at the top
        left.setBorder(BorderFactory.createTitledBorder("New ticket"));
        left.add(form, BorderLayout.NORTH);

        JScrollPane right = new JScrollPane(table);
        right.setPreferredSize(new Dimension(760, 420));
        right.setBorder(BorderFactory.createTitledBorder("My tickets (double-click for details)"));

        getContentPane().add(left, BorderLayout.WEST);
        getContentPane().add(right, BorderLayout.CENTER);
    }

    private static void addRow(JPanel form, int row, JLabel label, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.NORTHWEST;
        form.add(label, c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        form.add(field, c);
    }

    private void updateLabels() {
        boolean hardware = categoryBox.getSelectedItem() == Category.HARDWARE;
        itemLabel.setText(hardware ? "Device:" : "Software name:");
        itemInfoLabel.setText(hardware ? "Location:" : "Version:");
    }

    private void createTicket() {
        Request request = Request.createTicket((Category) categoryBox.getSelectedItem(),
                titleField.getText().trim(), descriptionArea.getText().trim(),
                (TicketPriority) priorityBox.getSelectedItem(),
                itemField.getText().trim(), itemInfoField.getText().trim());
        sendAction(request, response -> {
            showStatus("Ticket #" + response.tickets().get(0).id() + " was created.");
            titleField.setText("");
            itemField.setText("");
            itemInfoField.setText("");
            descriptionArea.setText("");
            descriptionArea.repaint(); // Arabic letters can be taller than the line and leave marks
        });
    }

    @Override
    void refresh() {
        sendQuietly(Request.of(Command.MY_TICKETS), response -> table.setTickets(response.tickets()));
    }

    @Override
    void updateButtons() {
        createButton.setEnabled(!isBusy());
    }
}
