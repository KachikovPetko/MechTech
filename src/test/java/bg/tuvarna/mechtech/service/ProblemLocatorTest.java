package bg.tuvarna.mechtech.service;

import bg.tuvarna.mechtech.model.RepairOrder;
import bg.tuvarna.mechtech.model.enums.CarZone;
import bg.tuvarna.mechtech.model.enums.Specialization;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ProblemLocatorTest {

    private final ProblemLocator locator = new ProblemLocator();

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            Скърцат предните спирачки при спиране         | BRAKE_FL,BRAKE_FR
            Стърже отзад при спиране                      | BRAKE_RL,BRAKE_RR
            Воланът вибрира при спиране от висока скорост | BRAKE_FL,BRAKE_FR
            Съединителят приплъзва под товар              | TRANSMISSION
            При смяна на скоростите се чува стържене      | TRANSMISSION
            Годишно обслужване - масло и филтри           | OIL
            Климатикът не охлажда                         | AIR_CONDITIONING
            Трака отпред на неравности                    | SUSPENSION_FL,SUSPENSION_FR
            Не светят късите светлини                     | HEADLIGHT_L,HEADLIGHT_R
            Не светят задните светлини                    | TAILLIGHT_L,TAILLIGHT_R
            Изгорели крушки, инсталацията е в норма       | HEADLIGHT_L,HEADLIGHT_R
            Повреден EGR клапан, няма наличен в склада    | EXHAUST
            Окислени клеми, проверява се и акумулаторът   | BATTERY
            Колата не пали                                | BATTERY,ALTERNATOR
            Губи мощност и пуши черно                     | ENGINE
            Хлътнала предна дясна врата след паркинг      | DOOR_FR
            Задната лява врата не се отваря               | DOOR_RL
            Пукната задна броня                           | REAR_BUMPER
            Двигателят прегрява и губи антифриз           | ENGINE,COOLING
            Износен феродов диск                          | TRANSMISSION
            Двигателят спира на светофар                  | ENGINE
            """)
    void findsThePartsInTheDescription(String text, String zones) {
        assertThat(ProblemLocator.zonesIn(text))
                .containsExactlyInAnyOrder(Arrays.stream(zones.split(",")).map(CarZone::valueOf).toArray(CarZone[]::new));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            Скърца предната лява спирачка                          | BRAKE_FL
            Скърца спирачката отпред вдясно                        | BRAKE_FR
            Скърца спирачката, отзад вляво                         | BRAKE_RL
            Отпред вляво, скърца спирачката                        | BRAKE_FL
            Скърцат предните спирачки, износена е лявата накладка  | BRAKE_FL
            Износена задна дясна накладка, предните са в норма     | BRAKE_RR
            Износени предна лява и задна дясна накладка            | BRAKE_FL,BRAKE_RR
            Износени предни леви и десни накладки                  | BRAKE_FL,BRAKE_FR
            Тече десният преден амортисьор                         | SUSPENSION_FR
            Спукана задна лява гума                                | WHEEL_RL
            Гумите са износени                                     | WHEEL_FL,WHEEL_FR,WHEEL_RL,WHEEL_RR
            Не свети левият фар                                    | HEADLIGHT_L
            Не свети десният стоп                                  | TAILLIGHT_R
            Скъсан маншон на лявата полуоска                       | DRIVESHAFT_L
            Одраскан заден десен калник                            | FENDER_RR
            Одраскани преден ляв и заден десен калник              | FENDER_FL,FENDER_RR
            Пукнато челно стъкло                                   | WINDSCREEN
            Стъклото на предната дясна врата не се вдига           | WINDOW_FR
            Спирачките скърцат при завой наляво                    | BRAKE_FL,BRAKE_FR
            Предната дясна спирачка не е наред                     | BRAKE_FR
            """)
    void onlyTheNamedSideIsMarked(String text, String zones) {
        findsThePartsInTheDescription(text, zones);
    }

    @Test
    void diagnosisAndDescriptionCompleteEachOther() {
        RepairOrder order = order("Скърца отпред вляво при спиране", Specialization.BRAKES);
        order.setDiagnosis("Износена накладка");
        assertThat(locator.locate(order)).as("страната е само в описанието").containsExactly(CarZone.BRAKE_FL);

        order.setDiagnosis("Износена задна дясна накладка");
        assertThat(locator.locate(order)).as("диагностиката е по-точна").containsExactly(CarZone.BRAKE_RR);
    }

    @Test
    void allPartsFitInTheColumn() {
        assertThat(Arrays.stream(CarZone.values()).map(Enum::name).collect(java.util.stream.Collectors.joining(",")))
                .hasSizeLessThanOrEqualTo(500);
    }

    @Test
    void bothSidesShareOneName() {
        assertThat(CarZone.named(EnumSet.of(CarZone.BRAKE_FL, CarZone.BRAKE_FR, CarZone.WHEEL_RL)))
                .extracting(CarZone.Named::label).containsExactly("Предни спирачки", "Задна лява гума");
    }

    @Test
    void handPickedPartsWinThenDiagnosisThenDescription() {
        RepairOrder order = order("Не пали", Specialization.ELECTRICAL);
        assertThat(locator.locate(order)).containsExactlyInAnyOrder(CarZone.BATTERY, CarZone.ALTERNATOR);

        order.setDiagnosis("Акумулаторът не държи заряд");
        assertThat(locator.locate(order)).containsExactly(CarZone.BATTERY);

        order.setProblemZones(List.of(CarZone.FUEL));
        assertThat(locator.locate(order)).containsExactly(CarZone.FUEL);

        order.setProblemZones(List.of());
        assertThat(locator.locate(order)).as("сервизът е махнал всички части").isEmpty();
    }

    @Test
    void unclearDescriptionFallsBackToSpecialization() {
        assertThat(locator.locate(order("Странен шум", Specialization.SUSPENSION)))
                .containsExactlyInAnyOrder(CarZone.SUSPENSION_FL, CarZone.SUSPENSION_FR, CarZone.SUSPENSION_RL, CarZone.SUSPENSION_RR);
        assertThat(locator.locate(order("Странен шум", Specialization.GENERAL))).isEmpty();
    }

    private static RepairOrder order(String problem, Specialization specialization) {
        RepairOrder order = new RepairOrder();
        order.setProblemDescription(problem);
        order.setRequiredSpecialization(specialization);
        return order;
    }
}
