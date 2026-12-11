
package com.parking;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ParkingService {

    public void displaySlots() {
        String sql =
            "SELECT * FROM parking_slots ORDER BY slot_id";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            System.out.println("\n--- PARKING SLOTS ---");

            while (rs.next()) {
                System.out.println(
                    rs.getString("slot_number")
                    + " | Type: " + rs.getString("vehicle_type")
                    + " | Occupied: "
                    + rs.getBoolean("is_occupied")
                );
            }

        } catch (SQLException e) {
            System.out.println(
                "Could not load slots: " + e.getMessage()
            );
        }
    }

    // Register a vehicle only in a free, suitable slot.
    public boolean registerVehicle(
            Vehicle vehicle, String slotNumber) {

        String findSlotSql = """
            SELECT slot_id
            FROM parking_slots
            WHERE slot_number = ?
              AND vehicle_type = ?
              AND is_occupied = FALSE
            FOR UPDATE
            """;

        String insertVehicleSql = """
            INSERT INTO vehicles
                (vehicle_number, owner_name, vehicle_type, slot_id)
            VALUES (?, ?, ?, ?)
            """;

        String occupySlotSql = """
            UPDATE parking_slots
            SET is_occupied = TRUE
            WHERE slot_id = ?
              AND is_occupied = FALSE
            """;

        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);

            try {
                int slotId;

                // Lock and check the slot.
                try (PreparedStatement ps =
                         con.prepareStatement(findSlotSql)) {

                    ps.setString(1, slotNumber);
                    ps.setString(2, vehicle.getVehicleType());

                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            con.rollback();
                            System.out.println(
                                "Slot unavailable or vehicle type "
                                + "does not match."
                            );
                            return false;
                        }

                        slotId = rs.getInt("slot_id");
                    }
                }

                // Add the vehicle record.
                try (PreparedStatement ps =
                         con.prepareStatement(insertVehicleSql)) {

                    ps.setString(1, vehicle.getVehicleNumber());
                    ps.setString(2, vehicle.getOwnerName());
                    ps.setString(3, vehicle.getVehicleType());
                    ps.setInt(4, slotId);
                    ps.executeUpdate();
                }

                // Mark the slot occupied.
                try (PreparedStatement ps =
                         con.prepareStatement(occupySlotSql)) {

                    ps.setInt(1, slotId);

                    if (ps.executeUpdate() != 1) {
                        con.rollback();
                        System.out.println(
                            "Could not reserve the slot."
                        );
                        return false;
                    }
                }

                con.commit();
                System.out.println(
                    "Vehicle registered successfully!"
                );
                return true;

            } catch (SQLException e) {
                con.rollback();
                System.out.println(
                    "Registration failed: " + e.getMessage()
                );
                return false;

            } finally {
                con.setAutoCommit(true);
            }

        } catch (SQLException e) {
            System.out.println(
                "Database error: " + e.getMessage()
            );
            return false;
        }
    }

    // Release a registered vehicle and record its exit time.
    public boolean releaseSlot(String slotNumber) {

        String findVehicleSql = """
            SELECT v.vehicle_id
            FROM vehicles v
            JOIN parking_slots p ON v.slot_id = p.slot_id
            WHERE p.slot_number = ?
              AND p.is_occupied = TRUE
              AND v.exit_time IS NULL
            FOR UPDATE
            """;

        String updateVehicleSql = """
            UPDATE vehicles
            SET exit_time = CURRENT_TIMESTAMP
            WHERE vehicle_id = ?
              AND exit_time IS NULL
            """;

        String releaseSlotSql = """
            UPDATE parking_slots
            SET is_occupied = FALSE
            WHERE slot_number = ?
              AND is_occupied = TRUE
            """;

        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);

            try {
                int vehicleId;

                // Find the active vehicle in this slot.
                try (PreparedStatement ps =
                         con.prepareStatement(findVehicleSql)) {

                    ps.setString(1, slotNumber);

                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            con.rollback();
                            System.out.println(
                                "No active registered vehicle "
                                + "found in this slot."
                            );
                            return false;
                        }

                        vehicleId = rs.getInt("vehicle_id");
                    }
                }

                // Record the exit time.
                try (PreparedStatement ps =
                         con.prepareStatement(updateVehicleSql)) {

                    ps.setInt(1, vehicleId);

                    if (ps.executeUpdate() != 1) {
                        con.rollback();
                        return false;
                    }
                }

                // Make the slot available.
                try (PreparedStatement ps =
                         con.prepareStatement(releaseSlotSql)) {

                    ps.setString(1, slotNumber);

                    if (ps.executeUpdate() != 1) {
                        con.rollback();
                        return false;
                    }
                }

                con.commit();
                System.out.println(
                    "Vehicle exit recorded. Slot "
                    + slotNumber + " released."
                );
                return true;

            } catch (SQLException e) {
                con.rollback();
                System.out.println(
                    "Release failed: " + e.getMessage()
                );
                return false;

            } finally {
                con.setAutoCommit(true);
            }

        } catch (SQLException e) {
            System.out.println(
                "Database error: " + e.getMessage()
            );
            return false;
        }
    }

    // Simple slot parking method retained for earlier tests.
    public boolean parkVehicle(String slotNumber) {
        String sql = """
            UPDATE parking_slots
            SET is_occupied = TRUE
            WHERE slot_number = ?
              AND is_occupied = FALSE
            """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, slotNumber);
            return ps.executeUpdate() == 1;

        } catch (SQLException e) {
            System.out.println(
                "Parking failed: " + e.getMessage()
            );
            return false;
        }
    }
}
