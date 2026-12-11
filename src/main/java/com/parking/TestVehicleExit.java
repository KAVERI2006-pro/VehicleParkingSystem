
package com.parking;

public class TestVehicleExit {

    public static void main(String[] args) {

        ParkingService service = new ParkingService();

        System.out.println("Before vehicle exit:");
        service.displaySlots();

        boolean success = service.releaseSlot("A01");

        if (success) {
            System.out.println("Exit test passed!");
        } else {
            System.out.println("Exit test failed.");
        }

        System.out.println("\nAfter vehicle exit:");
        service.displaySlots();
    }
}
