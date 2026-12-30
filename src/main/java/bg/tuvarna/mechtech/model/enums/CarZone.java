package bg.tuvarna.mechtech.model.enums;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Част от колата, която може да се оцвети в 3D изгледа. Имената съвпадат с тези в static/js/car3d.js;
 * F/R отпред - предна/задна, L/R накрая - лява/дясна страна (гледано от шофьора). */
public enum CarZone {
    ENGINE("Двигател", Group.ENGINE_BAY),
    OIL("Масло и филтър", Group.ENGINE_BAY),
    COOLING("Охлаждане", Group.ENGINE_BAY),
    EXHAUST("Изпускателна система", Group.ENGINE_BAY),
    FUEL("Горивна система", Group.ENGINE_BAY),
    TRANSMISSION("Скоростна кутия и съединител", Group.ENGINE_BAY),
    BRAKE_FL("Предна лява спирачка", Group.CHASSIS),
    BRAKE_FR("Предна дясна спирачка", Group.CHASSIS),
    BRAKE_RL("Задна лява спирачка", Group.CHASSIS),
    BRAKE_RR("Задна дясна спирачка", Group.CHASSIS),
    SUSPENSION_FL("Предно ляво окачване", Group.CHASSIS),
    SUSPENSION_FR("Предно дясно окачване", Group.CHASSIS),
    SUSPENSION_RL("Задно ляво окачване", Group.CHASSIS),
    SUSPENSION_RR("Задно дясно окачване", Group.CHASSIS),
    WHEEL_FL("Предна лява гума", Group.CHASSIS),
    WHEEL_FR("Предна дясна гума", Group.CHASSIS),
    WHEEL_RL("Задна лява гума", Group.CHASSIS),
    WHEEL_RR("Задна дясна гума", Group.CHASSIS),
    DRIVESHAFT_L("Лява полуоска", Group.CHASSIS),
    DRIVESHAFT_R("Дясна полуоска", Group.CHASSIS),
    STEERING("Кормилно управление", Group.CHASSIS),
    BATTERY("Акумулатор", Group.ELECTRICAL),
    ALTERNATOR("Алтернатор и стартер", Group.ELECTRICAL),
    ELECTRONICS("Електроника и табло", Group.ELECTRICAL),
    HEADLIGHT_L("Ляв фар", Group.ELECTRICAL),
    HEADLIGHT_R("Десен фар", Group.ELECTRICAL),
    TAILLIGHT_L("Ляв стоп", Group.ELECTRICAL),
    TAILLIGHT_R("Десен стоп", Group.ELECTRICAL),
    AIR_CONDITIONING("Климатик", Group.ELECTRICAL),
    HOOD("Преден капак", Group.BODY),
    FRONT_BUMPER("Предна броня", Group.BODY),
    REAR_BUMPER("Задна броня", Group.BODY),
    DOOR_FL("Предна лява врата", Group.BODY),
    DOOR_FR("Предна дясна врата", Group.BODY),
    DOOR_RL("Задна лява врата", Group.BODY),
    DOOR_RR("Задна дясна врата", Group.BODY),
    FENDER_FL("Преден ляв калник", Group.BODY),
    FENDER_FR("Преден десен калник", Group.BODY),
    FENDER_RL("Заден ляв калник", Group.BODY),
    FENDER_RR("Заден десен калник", Group.BODY),
    TRUNK("Багажник", Group.BODY),
    ROOF("Таван", Group.BODY),
    WINDSCREEN("Челно стъкло", Group.BODY),
    REAR_WINDOW("Задно стъкло", Group.BODY),
    WINDOW_FL("Предно ляво странично стъкло", Group.BODY),
    WINDOW_FR("Предно дясно странично стъкло", Group.BODY),
    WINDOW_RL("Задно ляво странично стъкло", Group.BODY),
    WINDOW_RR("Задно дясно странично стъкло", Group.BODY),
    INTERIOR("Интериор", Group.BODY);

    public enum Group {
        ENGINE_BAY("Двигател и задвижване"),
        CHASSIS("Ходова част"),
        ELECTRICAL("Електрика и климатик"),
        BODY("Каросерия");

        private final String label;

        Group(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    private final String label;
    private final Group group;

    CarZone(String label, Group group) {
        this.label = label;
        this.group = group;
    }

    public String getLabel() {
        return label;
    }

    public Group getGroup() {
        return group;
    }

    /** Едно име за няколко части - когато са повредени и лявата, и дясната, се пише "Предни спирачки". */
    public record Named(String label, Set<CarZone> zones) {
        public String codes() {
            return zones.stream().map(Enum::name).collect(Collectors.joining(","));
        }
    }

    /** По-големите групи са първи, за да имат предимство. */
    public static final List<Named> TOGETHER = List.of(
            new Named("Гуми и джанти", EnumSet.range(WHEEL_FL, WHEEL_RR)),
            new Named("Странични стъкла", EnumSet.range(WINDOW_FL, WINDOW_RR)),
            new Named("Предни спирачки", EnumSet.of(BRAKE_FL, BRAKE_FR)),
            new Named("Задни спирачки", EnumSet.of(BRAKE_RL, BRAKE_RR)),
            new Named("Предно окачване", EnumSet.of(SUSPENSION_FL, SUSPENSION_FR)),
            new Named("Задно окачване", EnumSet.of(SUSPENSION_RL, SUSPENSION_RR)),
            new Named("Предни гуми", EnumSet.of(WHEEL_FL, WHEEL_FR)),
            new Named("Задни гуми", EnumSet.of(WHEEL_RL, WHEEL_RR)),
            new Named("Полуоски", EnumSet.of(DRIVESHAFT_L, DRIVESHAFT_R)),
            new Named("Фарове", EnumSet.of(HEADLIGHT_L, HEADLIGHT_R)),
            new Named("Стопове", EnumSet.of(TAILLIGHT_L, TAILLIGHT_R)),
            new Named("Предни врати", EnumSet.of(DOOR_FL, DOOR_FR)),
            new Named("Задни врати", EnumSet.of(DOOR_RL, DOOR_RR)),
            new Named("Предни калници", EnumSet.of(FENDER_FL, FENDER_FR)),
            new Named("Задни калници", EnumSet.of(FENDER_RL, FENDER_RR)));

    /** Частите с възможно най-кратки имена, в реда на изброяването. */
    public static List<Named> named(Set<CarZone> zones) {
        Set<CarZone> left = EnumSet.noneOf(CarZone.class);
        left.addAll(zones);
        List<Named> result = new ArrayList<>();
        for (Named group : TOGETHER) {
            if (left.containsAll(group.zones())) {
                result.add(group);
                left.removeAll(group.zones());
            }
        }
        left.forEach(z -> result.add(new Named(z.label, EnumSet.of(z))));
        result.sort(Comparator.comparing(n -> n.zones().iterator().next()));
        return result;
    }
}
