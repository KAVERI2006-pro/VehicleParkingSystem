
package com.parking;

public class TestParkingService {
    public static void main(String[] args) {
        ParkingService service = new ParkingService();

        service.displaySlots();

        if (service.parkVehicle("A01")) {
            System.out.println("Vehicle parked in A01.");
        } else {
            System.out.println("A01 is occupied or unavailable.");
        }

        service.displaySlots();

        if (service.releaseSlot("A01")) {
            System.out.println("Slot A01 released.");
        } else {
            System.out.println("A01 was not occupied.");
        }

        service.displaySlots();
    }
}

