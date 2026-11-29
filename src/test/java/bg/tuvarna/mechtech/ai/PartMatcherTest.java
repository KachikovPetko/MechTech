package bg.tuvarna.mechtech.ai;

import org.junit.jupiter.api.Test;

import java.util.List;

import static bg.tuvarna.mechtech.TestData.part;
import static org.assertj.core.api.Assertions.assertThat;

class PartMatcherTest {

    @Test
    void matchesByCatalogNumber() {
        var result = PartMatcher.match(List.of("bp-001"), List.of(part(1, "BP-001", 2, 1, "10")));
        assertThat(result).singleElement().satisfies(p -> assertThat(p.partId()).isEqualTo(1L));
    }

    @Test
    void matchesByWordStem() {
        var pads = part(1, "BP-001", 2, 1, "10");
        pads.setName("Спирачни накладки предни");
        var result = PartMatcher.match(List.of("накладка за спирачка"), List.of(pads));
        assertThat(result).singleElement().satisfies(p -> assertThat(p.partNumber()).isEqualTo("BP-001"));
    }

    @Test
    void sameCatalogPartIsListedOnce() {
        var pads = part(1, "BP-001", 2, 1, "10");
        pads.setName("Спирачни накладки");
        var result = PartMatcher.match(List.of("BP-001", "спирачни накладки"), List.of(pads));
        assertThat(result).hasSize(1);
    }

    @Test
    void stripsInventedCatalogCodes() {
        assertThat(PartMatcher.stripInventedCode("TO-1234 - Синхронизатор на първа скорост"))
                .isEqualTo("Синхронизатор на първа скорост");
        assertThat(PartMatcher.stripInventedCode("BOSCH 0 442 200 001 - Стартер")).isEqualTo("Стартер");
        assertThat(PartMatcher.stripInventedCode("акумулатор")).isEqualTo("акумулатор");
    }

    @Test
    void unknownPartIsKeptWithoutCatalogLink() {
        var result = PartMatcher.match(List.of("XY-99 - Ремък"), List.of());
        assertThat(result).singleElement().satisfies(p -> {
            assertThat(p.name()).isEqualTo("Ремък");
            assertThat(p.inCatalog()).isFalse();
        });
    }
}
