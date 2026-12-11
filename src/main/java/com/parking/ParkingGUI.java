
package com.parking;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;

public class ParkingGUI extends JFrame {

    private final ParkingService service = new ParkingService();

    public ParkingGUI() {
        setTitle("Vehicle Parking and Slot Management System");
        setSize(950, 580);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 15));
        mainPanel.setBorder(
            BorderFactory.createEmptyBorder(20, 20, 20, 20)
        );

        JLabel heading = new JLabel(
            "VEHICLE PARKING MANAGEMENT SYSTEM",
            SwingConstants.CENTER
        );
        heading.setFont(new Font("Arial", Font.BOLD, 24));

        JLabel welcome = new JLabel(
            "Manage parking slots and vehicle records",
            SwingConstants.CENTER
        );
        welcome.setFont(new Font("Arial", Font.PLAIN, 16));

        JPanel topPanel = new JPanel(new GridLayout(2, 1, 5, 5));
        topPanel.add(heading);
        topPanel.add(welcome);

        JButton registerButton = new JButton("Register Vehicle");
        JButton slotsButton = new JButton("View Parking Slots");
        JButton releaseButton = new JButton("Release Vehicle");
        JButton historyButton = new JButton("Vehicle History");

        registerButton.addActionListener(e -> registerVehicle());
        slotsButton.addActionListener(e -> showParkingSlots());
        releaseButton.addActionListener(e -> releaseVehicle());
        historyButton.addActionListener(e -> showVehicleHistory());

        JPanel buttonPanel = new JPanel(
            new GridLayout(2, 2, 15, 15)
        );
        buttonPanel.setBorder(
            BorderFactory.createEmptyBorder(35, 60, 35, 60)
        );

        buttonPanel.add(registerButton);
        buttonPanel.add(slotsButton);
        buttonPanel.add(releaseButton);
        buttonPanel.add(historyButton);

        JLabel statusLabel = new JLabel(
            "Application ready",
            SwingConstants.CENTER
        );
        statusLabel.setFont(new Font("Arial", Font.PLAIN, 14));

        mainPanel.add(topPanel, BorderLayout.NORTH);
        mainPanel.add(buttonPanel, BorderLayout.CENTER);
        mainPanel.add(statusLabel, BorderLayout.SOUTH);

        add(mainPanel);
    }

    // Show the current status of every parking slot
    private void showParkingSlots() {
        String sql = """
            SELECT slot_number, vehicle_type, is_occupied
            FROM parking_slots
            ORDER BY slot_id
            """;

        StringBuilder message = new StringBuilder();

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                message.append("Slot: ")
                    .append(rs.getString("slot_number"))
                    .append(" | Type: ")
                    .append(rs.getString("vehicle_type"))
                    .append(" | Status: ")
                    .append(
                        rs.getBoolean("is_occupied")
                            ? "Occupied"
                            : "Available"
                    )
                    .append("\n");
            }

            JOptionPane.showMessageDialog(
                this,
                message.length() == 0
                    ? "No parking slots found."
                    : message.toString(),
                "Parking Slot Status",
                JOptionPane.INFORMATION_MESSAGE
            );

        } catch (SQLException ex) {
            showError("Could not load parking slots:\n"
                + ex.getMessage());
        }
    }

    // Register a new vehicle
    private void registerVehicle() {
        JTextField numberField = new JTextField();
        JTextField ownerField = new JTextField();

        JComboBox<String> typeBox = new JComboBox<>(
            new String[]{"Car", "Bike"}
        );

        JComboBox<String> slotBox = new JComboBox<>(
            new String[]{"A01", "A02", "A03", "B01", "B02"}
        );

        Object[] fields = {
            "Vehicle Number:", numberField,
            "Owner Name:", ownerField,
            "Vehicle Type:", typeBox,
            "Parking Slot:", slotBox
        };

        int result = JOptionPane.showConfirmDialog(
            this,
            fields,
            "Register Vehicle",
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE
        );

        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        String number = numberField.getText()
            .trim().toUpperCase();
        String owner = ownerField.getText().trim();
        String type = (String) typeBox.getSelectedItem();
        String slot = (String) slotBox.getSelectedItem();

        if (number.isEmpty() || owner.isEmpty()) {
            showError("Please enter the vehicle number and owner name.");
            return;
        }

        Vehicle vehicle = new Vehicle(number, owner, type);
        boolean success = service.registerVehicle(vehicle, slot);

        if (success) {
            JOptionPane.showMessageDialog(
                this,
                "Vehicle registered successfully!\n"
                    + "Vehicle: " + number
                    + "\nSlot: " + slot,
                "Registration Successful",
                JOptionPane.INFORMATION_MESSAGE
            );
        } else {
            showError(
                "Registration failed.\n"
                + "The slot may be occupied or its type may not match."
            );
        }
    }

    // Release a vehicle and record its exit time
    private void releaseVehicle() {
        JTextField slotField = new JTextField();

        Object[] fields = {
            "Enter occupied slot number (e.g. A01):",
            slotField
        };

        int result = JOptionPane.showConfirmDialog(
            this,
            fields,
            "Release Vehicle",
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE
        );

        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        String slot = slotField.getText()
            .trim().toUpperCase();

        if (slot.isEmpty()) {
            showError("Please enter a slot number.");
            return;
        }

        boolean success = service.releaseSlot(slot);

        if (success) {
            JOptionPane.showMessageDialog(
                this,
                "Vehicle exit recorded successfully.\n"
                    + "Slot " + slot + " is now available.",
                "Vehicle Released",
                JOptionPane.INFORMATION_MESSAGE
            );
        } else {
            showError(
                "Could not release slot " + slot + ".\n"
                + "Check that it contains an active registered vehicle."
            );
        }
    }

    // Format timestamps so the full date and time are readable
    private String formatTimestamp(Timestamp timestamp) {
        if (timestamp == null) {
            return "Still parked";
        }

        return timestamp.toLocalDateTime().format(
            DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss")
        );
    }

    // Show complete vehicle history in a scrollable table
    private void showVehicleHistory() {
        String sql = """
            SELECT v.vehicle_number,
                   v.owner_name,
                   v.vehicle_type,
                   p.slot_number,
                   v.entry_time,
                   v.exit_time
            FROM vehicles v
            LEFT JOIN parking_slots p
                ON v.slot_id = p.slot_id
            ORDER BY v.vehicle_id DESC
            """;

        String[] columns = {
            "Vehicle Number",
            "Owner Name",
            "Vehicle Type",
            "Slot",
            "Entry Time",
            "Exit Time"
        };

        DefaultTableModel model = new DefaultTableModel(
            columns, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                model.addRow(new Object[]{
                    rs.getString("vehicle_number"),
                    rs.getString("owner_name"),
                    rs.getString("vehicle_type"),
                    rs.getString("slot_number"),
                    formatTimestamp(rs.getTimestamp("entry_time")),
                    formatTimestamp(rs.getTimestamp("exit_time"))
                });
            }

            JTable table = new JTable(model);
            table.setFont(new Font("Arial", Font.PLAIN, 13));
            table.setRowHeight(25);
            table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
            table.setFillsViewportHeight(true);

            table.getColumnModel().getColumn(0).setPreferredWidth(140);
            table.getColumnModel().getColumn(1).setPreferredWidth(150);
            table.getColumnModel().getColumn(2).setPreferredWidth(110);
            table.getColumnModel().getColumn(3).setPreferredWidth(70);
            table.getColumnModel().getColumn(4).setPreferredWidth(180);
            table.getColumnModel().getColumn(5).setPreferredWidth(180);

            JScrollPane scrollPane = new JScrollPane(table);
            scrollPane.setPreferredSize(new Dimension(850, 350));

            JOptionPane.showMessageDialog(
                this,
                scrollPane,
                "Vehicle History",
                JOptionPane.INFORMATION_MESSAGE
            );

        } catch (SQLException ex) {
            showError("Could not load vehicle history:\n"
                + ex.getMessage());
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(
            this,
            message,
            "Notice",
            JOptionPane.WARNING_MESSAGE
        );
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            ParkingGUI window = new ParkingGUI();
            window.setVisible(true);
        });
    }
}
