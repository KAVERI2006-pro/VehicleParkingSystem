
package com.parking;

public class ParkingSlot {
    private int slotId;
    private String slotNumber;
    private String vehicleType;
    private boolean occupied;

    public ParkingSlot(int slotId, String slotNumber, String vehicleType) {
        this.slotId = slotId;
        this.slotNumber = slotNumber;
        this.vehicleType = vehicleType;
        this.occupied = false;
    }

    public int getSlotId() {
        return slotId;
    }

    public String getSlotNumber() {
        return slotNumber;
    }

    public String getVehicleType() {
        return vehicleType;
    }

    public boolean isOccupied() {
        return occupied;
    }

    public void setOccupied(boolean occupied) {
        this.occupied = occupied;
    }
}
