
package com.parking;

public class TestVehicleRegistration {

    public static void main(String[] args) {

        ParkingService service = new ParkingService();

        Vehicle vehicle = new Vehicle(
            "KA01AB1234",
            "Test Owner",
            "Car"
        );

        boolean success = service.registerVehicle(
            vehicle,
            "A01"
        );

        if (success) {
            System.out.println("Test passed!");
        } else {
            System.out.println("Registration was not successful.");
        }

        service.displaySlots();
    }
}
