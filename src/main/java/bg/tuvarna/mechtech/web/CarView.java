package bg.tuvarna.mechtech.web;

import bg.tuvarna.mechtech.model.RepairOrder;
import bg.tuvarna.mechtech.model.enums.CarZone;
import bg.tuvarna.mechtech.model.enums.OrderStatus;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Данните, които 3D изгледът чете от страницата. fixed - ремонтът е готов и частите са в зелено, а не в червено. */
public record CarView(String file, Set<CarZone> zones, boolean fixed) {

    private static final String LABELS = Arrays.stream(CarZone.values())
            .map(z -> z.name() + ":" + z.getLabel()).collect(Collectors.joining("|"));

    private static final String TOGETHER = CarZone.TOGETHER.stream()
            .map(n -> n.label() + ":" + n.codes()).collect(Collectors.joining("|"));

    static CarView of(RepairOrder order, Set<CarZone> zones) {
        return new CarView(order.getCar().getShape().getFile(), zones,
                order.getStatus() == OrderStatus.COMPLETED || order.getStatus() == OrderStatus.DELIVERED);
    }

    public String codes() {
        return zones.stream().map(Enum::name).collect(Collectors.joining(","));
    }

    public String labels() {
        return LABELS;
    }

    /** Общите имена за етикетите върху модела: "Предни спирачки:BRAKE_FL,BRAKE_FR|..." */
    public String together() {
        return TOGETHER;
    }

    public List<CarZone.Named> named() {
        return CarZone.named(zones);
    }

    public String names() {
        return named().stream().map(CarZone.Named::label).collect(Collectors.joining(", "));
    }
}
