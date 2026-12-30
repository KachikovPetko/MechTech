package bg.tuvarna.mechtech.service;

import bg.tuvarna.mechtech.model.RepairOrder;
import bg.tuvarna.mechtech.model.enums.CarZone;
import bg.tuvarna.mechtech.model.enums.Specialization;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static bg.tuvarna.mechtech.model.enums.CarZone.*;

/**
 * Кои части на колата са проблемни. Първо се гледа какво е посочил сервизът, после диагностиката
 * (тя е по-точна от оплакването), после описанието на клиента и накрая - специализацията.
 * Ако е казано отпред/отзад и отляво/отдясно, се посочва само тази част; иначе - и двете страни.
 */
@Component
public class ProblemLocator {

    private static final Pattern REAR = words("задн|заден|отзад");
    private static final Pattern FRONT = words("предн|преден|отпред");
    private static final Pattern LEFT = words("\\b(ляв\\w*|леви(я|ят|те)?|вляво|отляво)\\b");          // без "наляво" и "лева"
    private static final Pattern RIGHT = words("\\b(дясн\\w*|десн\\w*|десен|вдясно|отдясно)\\b");
    private static final Pattern CORNER = words("(предн|преден|задн|заден)\\w*\\s+(ляв|лев|дясн|десн|десен)|(ляв|лев|дясн|десн|десен)\\w*\\s+(предн|преден|задн|заден)");
    private static final Pattern FINE = words("(?<!не е |не са )(в норма|наред)|\\bизправн|без забележки");
    private static final String PHRASE_END = "[,.;\\n]| но ";

    private record Rule(Pattern words, CarZone zone) {
        Rule(String words, CarZone zone) {
            this(ProblemLocator.words(words), zone);
        }
    }

    /** Части, които са по една в колата. */
    private static final List<Rule> RULES = List.of(
            new Rule("двигател|мощност|прескач|чука|свещ|дими|пуши|ангренаж|ремък|компреси", ENGINE),
            new Rule("масло(?!.{0,12}кути)|маслен|годишно обслужване|планово обслужване", OIL),
            new Rule("радиатор|антифриз|прегр|термостат|водна помпа|охладител", COOLING),
            new Rule("ауспух|катализ|гърне|\\begr\\b|dpf|изпускател", EXHAUST),
            new Rule("горив|резервоар|дюз|бензинова помпа|нафта", FUEL),
            new Rule("скоростна|скоростите|съединител|феродов|предавк|синхронизатор|диференциал", TRANSMISSION),
            new Rule("акумулатор|клеми|не пали|не тръгва", BATTERY),
            new Rule("алтернатор|генератор|стартер|не пали|не тръгва", ALTERNATOR),
            new Rule("табло|сензор|check|датчик|бушон|инсталаци", ELECTRONICS),
            new Rule("климатик|фреон|парно|отоплени|филтър купе", AIR_CONDITIONING),
            new Rule("кормил|волан|хидравлика|накрайни", STEERING),
            new Rule("капак", HOOD),
            new Rule("багажник", TRUNK),
            new Rule("таван|покрив|люк", ROOF),
            new Rule("седалк|колан|тапицери|интериор", INTERIOR));

    private enum Corner { FL, FR, RL, RR }

    /** Части, които са по няколко - коя точно е, зависи от мястото. */
    private enum Kind {
        BRAKE("спирач|спиран|накладк|(?<!феродов )диск"),
        SUSPENSION("амортис|окачв|неравност|носач|шарнир|тампон|пружин"),
        WHEEL("\\bгум[аи]\\b|гумата|гумите|джант|баланс"),
        FENDER("калник"),
        DOOR("врат"),
        WINDOW("стъкл"),
        GLASS("стъкл|чистачк"),
        LIGHT("\\bфар|светлин|крушк|мигач|\\bстоп(а|ът|ове|овете)?\\b"),
        DRIVESHAFT("полуос|каре|маншон"),
        BUMPER("броня");

        private final Pattern words;

        Kind(String words) {
            this.words = words(words);
        }

        boolean isIn(String phrase) {
            if (!words.matcher(phrase).find()) {
                return false;
            }
            boolean side = has(LEFT, phrase) || has(RIGHT, phrase) || phrase.contains("странич") || phrase.contains("врат");
            return switch (this) {
                case WINDOW -> side;
                case GLASS -> !side;
                case DOOR -> !phrase.contains("стъкл");      // "стъклото на вратата" е само стъклото
                default -> true;
            };
        }

        CarZone at(Corner corner) {
            boolean front = corner == Corner.FL || corner == Corner.FR;
            String side = corner.name().substring(1);
            return switch (this) {
                case GLASS -> front ? WINDSCREEN : REAR_WINDOW;
                case BUMPER -> front ? FRONT_BUMPER : REAR_BUMPER;
                case LIGHT -> CarZone.valueOf((front ? "HEADLIGHT_" : "TAILLIGHT_") + side);
                case DRIVESHAFT -> CarZone.valueOf("DRIVESHAFT_" + side);
                default -> CarZone.valueOf(name() + "_" + corner);
            };
        }
    }

    /** Къде е частта: възможните места и дали изобщо е казано отпред/отзад и отляво/отдясно. */
    private record Place(Set<Corner> corners, boolean axle, boolean side) {

        static Place in(Kind kind, String phrase) {
            String text = phrase;
            if (kind == Kind.LIGHT) {
                text += (phrase.contains("стоп") ? " задни" : "") + (phrase.contains("фар") ? " предни" : "");
            }
            Set<Corner> exact = EnumSet.noneOf(Corner.class);
            Matcher m = CORNER.matcher(text);
            while (m.find()) {
                exact.add(Corner.valueOf((m.group().contains("пред") ? "F" : "R") + (m.group().contains("л") ? "L" : "R")));
            }
            if (exact.size() > 1) {
                return new Place(exact, true, true);        // "предна лява и задна дясна"
            }
            boolean front = has(FRONT, text), rear = has(REAR, text), left = has(LEFT, text), right = has(RIGHT, text);
            boolean axle = front || rear, side = left || right;
            Set<Corner> corners = EnumSet.noneOf(Corner.class);
            for (Corner c : Corner.values()) {
                boolean f = c == Corner.FL || c == Corner.FR, l = c == Corner.FL || c == Corner.RL;
                if ((!axle || (f ? front : rear)) && (!side || (l ? left : right))) {
                    corners.add(c);
                }
            }
            return new Place(corners, axle, side);
        }

        /** "Скърцат предните" + "износена лява накладка" = предна лява; две различни места остават и двете. */
        Place and(Place other) {
            Set<Corner> common = EnumSet.copyOf(corners);
            common.retainAll(other.corners);
            boolean bothExact = axle && side && other.axle && other.side;
            if (common.isEmpty() || bothExact) {
                common.addAll(corners);
                common.addAll(other.corners);
            }
            return new Place(common, axle || other.axle, side || other.side);
        }

        /** Диагностиката е водеща, а описанието само допълва каквото липсва в нея. */
        Place completedBy(Place description) {
            boolean adds = description != null && (!axle && description.axle || !side && description.side);
            if (!adds || Collections.disjoint(corners, description.corners)) {
                return this;
            }
            return and(description);
        }
    }

    private record Found(Set<CarZone> zones, Map<Kind, Place> places) {
        boolean isEmpty() {
            return zones.isEmpty() && places.isEmpty();
        }
    }

    public Set<CarZone> locate(RepairOrder order) {
        if (order.getProblemZones() != null) {
            return order.getProblemZones();
        }
        Found diagnosis = read(order.getDiagnosis()), description = read(order.getProblemDescription());
        if (!diagnosis.isEmpty()) {
            diagnosis.places().replaceAll((kind, place) -> place.completedBy(description.places().get(kind)));
            return zones(diagnosis);
        }
        return description.isEmpty() ? usualFor(order.getRequiredSpecialization()) : zones(description);
    }

    static Set<CarZone> zonesIn(String text) {
        return zones(read(text));
    }

    private static Found read(String text) {
        Found found = new Found(EnumSet.noneOf(CarZone.class), new EnumMap<>(Kind.class));
        for (String phrase : phrases(text)) {
            RULES.stream().filter(r -> has(r.words(), phrase)).forEach(r -> found.zones().add(r.zone()));
            for (Kind kind : Kind.values()) {
                if (kind.isIn(phrase)) {
                    found.places().merge(kind, Place.in(kind, phrase), Place::and);
                }
            }
        }
        if (found.places().containsKey(Kind.BRAKE)) {
            found.zones().remove(STEERING);     // "воланът вибрира при спиране" е от дисковете
        }
        return found;
    }

    /** Отделните твърдения, без тези, че нещо е наред. Място без част ("отпред вляво") отива при съседното твърдение. */
    private static List<String> phrases(String text) {
        List<String> phrases = new ArrayList<>();
        String waiting = "";
        for (String phrase : text == null ? new String[0] : text.toLowerCase(Locale.ROOT).split(PHRASE_END)) {
            if (has(FINE, phrase)) {
                continue;
            }
            boolean part = RULES.stream().anyMatch(r -> has(r.words(), phrase))
                    || Arrays.stream(Kind.values()).anyMatch(k -> k.isIn(phrase));
            if (part) {
                phrases.add(waiting + phrase);
                waiting = "";
            } else if (phrases.isEmpty()) {
                waiting += phrase + " ";
            } else {
                String last = phrases.getLast();
                if (hasSide(phrase) && !hasSide(last) || hasAxle(phrase) && !hasAxle(last)) {
                    phrases.set(phrases.size() - 1, last + " " + phrase);
                }
            }
        }
        return phrases;
    }

    private static Set<CarZone> zones(Found found) {
        Set<CarZone> zones = EnumSet.copyOf(found.zones());
        found.places().forEach((kind, place) -> {
            // не е казано отпред или отзад: обикновено е отпред, само гумите се гледат всички
            boolean assumeFront = !place.axle() && kind != Kind.WHEEL;
            place.corners().stream().filter(c -> !assumeFront || c == Corner.FL || c == Corner.FR)
                    .forEach(c -> zones.add(kind.at(c)));
        });
        return zones;
    }

    private static Set<CarZone> usualFor(Specialization specialization) {
        return switch (specialization) {
            case ENGINE -> EnumSet.of(ENGINE);
            case TRANSMISSION -> EnumSet.of(TRANSMISSION);
            case ELECTRICAL -> EnumSet.of(ELECTRONICS);
            case BRAKES -> EnumSet.range(BRAKE_FL, BRAKE_RR);
            case SUSPENSION -> EnumSet.range(SUSPENSION_FL, SUSPENSION_RR);
            case AIR_CONDITIONING -> EnumSet.of(AIR_CONDITIONING);
            case BODYWORK, GENERAL -> EnumSet.noneOf(CarZone.class);    // няма как да се познае
        };
    }

    private static boolean hasSide(String text) {
        return has(LEFT, text) || has(RIGHT, text);
    }

    private static boolean hasAxle(String text) {
        return has(FRONT, text) || has(REAR, text);
    }

    private static boolean has(Pattern pattern, String text) {
        return pattern.matcher(text).find();
    }

    private static Pattern words(String regex) {
        return Pattern.compile(regex, Pattern.UNICODE_CHARACTER_CLASS);
    }
}
