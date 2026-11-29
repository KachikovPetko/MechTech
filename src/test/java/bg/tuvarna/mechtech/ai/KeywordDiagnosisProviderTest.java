package bg.tuvarna.mechtech.ai;

import bg.tuvarna.mechtech.model.enums.Priority;
import bg.tuvarna.mechtech.model.enums.Specialization;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static bg.tuvarna.mechtech.TestData.part;
import static org.assertj.core.api.Assertions.assertThat;

class KeywordDiagnosisProviderTest {

    private final KeywordDiagnosisProvider provider = new KeywordDiagnosisProvider();

    private DiagnosisSuggestion suggest(String text) {
        return provider.suggest(new DiagnosisRequest(text, "VW", "Golf", 2010, null, 200000), List.of());
    }

    @ParameterizedTest(name = "\"{0}\" -> {1}")
    @CsvSource(delimiter = '|', value = {
            "Скърцат спирачките отпред при спиране | BRAKES",
            "Двигателят чука и дими синьо | ENGINE",
            "Трудно превключва скоростите, съединителят буксува | TRANSMISSION",
            "Акумулаторът се изтощава и колата не пали сутрин | ELECTRICAL",
            "Трака отпред на неравности, амортисьорите | SUSPENSION",
            "Климатикът не духа студено | AIR_CONDITIONING",
            "Удар отзад, вдлъбната броня | BODYWORK",
            "Нещо не е наред | GENERAL"
    })
    void classifiesBySpecialization(String text, Specialization expected) {
        assertThat(suggest(text).specialization()).isEqualTo(expected);
    }

    @Test
    void urgentWhenCarDoesNotStart() {
        assertThat(suggest("Колата не пали").priority()).isEqualTo(Priority.URGENT);
    }

    @Test
    void lowForRoutineService() {
        assertThat(suggest("Годишно обслужване и смяна на масло").priority()).isEqualTo(Priority.LOW);
    }

    @Test
    void marksSourceAsFallback() {
        DiagnosisSuggestion s = suggest("спирачки");
        assertThat(s.source()).isEqualTo("fallback");
        assertThat(s.fromLlm()).isFalse();
        assertThat(s.causes()).isNotEmpty();
    }

    @Test
    void linksSuggestedPartsWithWarehouse() {
        var catalog = List.of(part(7, "BP-001", 4, 1, "85.50"));
        catalog.getFirst().setName("Спирачни накладки предни");
        DiagnosisSuggestion s = provider.suggest(new DiagnosisRequest("скърцат спирачките", null, null, null, null, null), catalog);
        assertThat(s.parts()).anySatisfy(p -> {
            assertThat(p.partId()).isEqualTo(7L);
            assertThat(p.inStock()).isEqualTo(4);
        });
    }
}
