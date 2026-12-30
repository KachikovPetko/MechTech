package bg.tuvarna.mechtech.ai;

import bg.tuvarna.mechtech.model.enums.Priority;
import bg.tuvarna.mechtech.model.enums.Specialization;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static bg.tuvarna.mechtech.TestData.part;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Тества обработката на отговора от модела, без истински модел (LlmClient е mock). */
class LlmDiagnosisProviderTest {

    private final LlmClient client = mock(LlmClient.class);
    private final LlmDiagnosisProvider provider = new LlmDiagnosisProvider(client, JsonMapper.builder().build());
    private final DiagnosisRequest request =
            new DiagnosisRequest("Скърцат спирачките", "VW", "Golf", 2010, "1.9 TDI", 210000);

    @Test
    void parsesValidAnswerAndMatchesParts() {
        when(client.modelName()).thenReturn("llama3.1:8b");
        when(client.chat(anyString(), anyString())).thenReturn("""
                Ето отговора:
                ```json
                {"causes":["Износени накладки","Изкривен диск"],"specialization":"BRAKES","priority":"HIGH",
                 "estimated_hours":1.5,"parts":["BP-001","Спирачен апарат"],"advice":"Провери и дисковете."}
                ```""");

        DiagnosisSuggestion s = provider.suggest(request, List.of(part(1, "BP-001", 3, 1, "85.50")));

        assertThat(s.fromLlm()).isTrue();
        assertThat(s.causes()).containsExactly("Износени накладки", "Изкривен диск");
        assertThat(s.specialization()).isEqualTo(Specialization.BRAKES);
        assertThat(s.priority()).isEqualTo(Priority.HIGH);
        assertThat(s.estimatedHours()).isEqualByComparingTo("1.5");
        assertThat(s.parts()).hasSize(2);
        assertThat(s.parts().getFirst().partId()).isEqualTo(1L);
        assertThat(s.parts().get(1).inCatalog()).isFalse();
        assertThat(s.modelName()).isEqualTo("llama3.1:8b");
    }

    @Test
    void knownSpecializationGoesInPromptAndCannotBeChangedByLlm() {
        when(client.chat(anyString(), contains("ELECTRICAL (Електрика и електроника)"))).thenReturn(
                "{\"causes\":[\"Изгорял бушон\"],\"specialization\":\"BRAKES\",\"priority\":\"HIGH\"}");

        DiagnosisSuggestion s = provider.suggest(request, List.of(),
                new SpecializationPrediction(Specialization.ELECTRICAL, 0.75, "v1"));

        assertThat(s.causes()).containsExactly("Изгорял бушон");
        assertThat(s.specialization()).isEqualTo(Specialization.ELECTRICAL);
        assertThat(s.classifierVersion()).isEqualTo("v1");
    }

    @Test
    void unknownEnumValuesFallBackToDefaults() {
        when(client.chat(anyString(), anyString())).thenReturn(
                "{\"causes\":[\"Нещо\"],\"specialization\":\"MAGIC\",\"priority\":\"ASAP\",\"estimated_hours\":-3}");

        DiagnosisSuggestion s = provider.suggest(request, List.of());

        assertThat(s.specialization()).isEqualTo(Specialization.GENERAL);
        assertThat(s.priority()).isEqualTo(Priority.NORMAL);
        assertThat(s.estimatedHours()).isNull();
    }

    @Test
    void failsWhenAnswerHasNoJson() {
        when(client.chat(anyString(), anyString())).thenReturn("Не знам.");
        assertThatThrownBy(() -> provider.suggest(request, List.of())).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void failsWhenNoCauses() {
        when(client.chat(anyString(), anyString())).thenReturn("{\"causes\":[]}");
        assertThatThrownBy(() -> provider.suggest(request, List.of())).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void promptContainsCarAndWarehouseParts() {
        String prompt = provider.buildUserPrompt(request, List.of(part(1, "BP-001", 3, 1, "85.50")));
        assertThat(prompt).contains("VW Golf", "210000", "Скърцат спирачките", "BP-001");
    }

    @Test
    void systemPromptListsAllSpecializations() {
        for (Specialization s : Specialization.values()) {
            assertThat(LlmDiagnosisProvider.SYSTEM_PROMPT).contains(s.name());
        }
    }
}
