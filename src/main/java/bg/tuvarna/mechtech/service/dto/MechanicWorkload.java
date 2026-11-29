package bg.tuvarna.mechtech.service.dto;

import bg.tuvarna.mechtech.model.MechanicProfile;

/** Механик + колко активни поръчки има в момента. */
public record MechanicWorkload(MechanicProfile profile, long activeOrders) {

    public int loadPercent() {
        int capacity = Math.max(1, profile.getMaxActiveOrders());
        return (int) Math.min(100, Math.round(activeOrders * 100.0 / capacity));
    }

    public boolean hasFreeCapacity() {
        return profile.isAvailable() && activeOrders < profile.getMaxActiveOrders();
    }
}
