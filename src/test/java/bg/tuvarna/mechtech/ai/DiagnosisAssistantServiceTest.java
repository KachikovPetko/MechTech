package bg.tuvarna.mechtech.ai;

import bg.tuvarna.mechtech.model.enums.Priority;
import bg.tuvarna.mechtech.model.enums.Specialization;
import bg.tuvarna.mechtech.repository.PartRepository;
import bg.tuvarna.mechtech.repository.RepairOrderRepository;
import bg.tuvarna.mechtech.service.CarService;
import bg.tuvarna.mechtech.service.EventLogService;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.ResourceAccessException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class DiagnosisAssistantServiceTest {

    private final LlmDiagnosisProvider llm = mock(LlmDiagnosisProvider.class);
    private final KeywordDiagnosisProvider fallback = new KeywordDiagnosisProvider();
    private final SpecializationClassifier classifier = mock(SpecializationClassifier.class);
    private final PartRepository parts = mock(PartRepository.class);
    private final DiagnosisRequest request = new DiagnosisRequest("Скърцат спирачките", null, null, null, null, null);

    private DiagnosisAssistantService service(boolean enabled) {
        when(parts.findAllByOrderByNameAsc()).thenReturn(List.of());
        if (mockingDetails(classifier).getStubbings().isEmpty()) {
            predicts(SpecializationPrediction.unavailable());
        }
        return new DiagnosisAssistantService(new AiProperties(enabled, "http://localhost:11434/v1", "", "llama3.1:8b", 5),
                llm, fallback, classifier, new ClassifierProperties(true, "http://localhost:8000", 1500, 0.5), parts, mock(CarService.class), mock(RepairOrderRepository.class), mock(EventLogService.class));
    }

    private void predicts(SpecializationPrediction prediction) {
        when(classifier.classify(any())).thenReturn(prediction);
    }

    private void llmAnswers(Specialization specialization) {
        DiagnosisSuggestion answer = new DiagnosisSuggestion(List.of("Причина"), specialization,
                Priority.HIGH, null, List.of(), "Съвет", "llm", "llama3.1:8b", 10);
        when(llm.suggest(any(), any())).thenReturn(answer);
        when(llm.suggest(any(), any(), any())).thenAnswer(call -> answer.withPrediction(call.getArgument(2)));
    }

    @Test
    void confidentClassifierDecidesSpecializationAndLlmTheRest() {
        llmAnswers(Specialization.BRAKES);
        predicts(new SpecializationPrediction(Specialization.ELECTRICAL, 0.8, "v1"));

        DiagnosisSuggestion s = service(true).suggest(request);

        assertThat(s.specialization()).isEqualTo(Specialization.ELECTRICAL);
        assertThat(s.specializationSource()).isEqualTo("classifier");
        assertThat(s.causes()).containsExactly("Причина");
        assertThat(s.toText()).contains("обучен модел v1, увереност 80%");
    }

    @Test
    void unsureClassifierDoesNotOverrideLlm() {
        llmAnswers(Specialization.BRAKES);
        predicts(new SpecializationPrediction(Specialization.ELECTRICAL, 0.49, "v1"));

        DiagnosisSuggestion s = service(true).suggest(request);

        assertThat(s.specialization()).isEqualTo(Specialization.BRAKES);
        assertThat(s.specializationSource()).isEqualTo("llm");
        assertThat(s.classifierVersion()).isNull();
    }

    @Test
    void withoutLlmClassifierReplacesKeywords() {
        when(llm.suggest(any(), any(), any())).thenThrow(new ResourceAccessException("Connection refused"));
        predicts(new SpecializationPrediction(Specialization.SUSPENSION, 0.6, "v1"));

        DiagnosisSuggestion s = service(true).suggest(request);

        assertThat(s.source()).isEqualTo("fallback");
        assertThat(s.specialization()).isEqualTo(Specialization.SUSPENSION);
        assertThat(s.causes()).anyMatch(c -> c.contains("амортисьори"));
    }

    @Test
    void whenModelIsDownUsesKeywordFallback() {
        when(llm.suggest(any(), any())).thenThrow(new ResourceAccessException("Connection refused"));

        DiagnosisSuggestion s = service(true).suggest(request);

        assertThat(s.source()).isEqualTo("fallback");
        assertThat(s.specializationSource()).isEqualTo("rules");
        assertThat(s.causes()).isNotEmpty();
    }

    @Test
    void whenDisabledDoesNotCallModel() {
        DiagnosisSuggestion s = service(false).suggest(request);

        assertThat(s.source()).isEqualTo("fallback");
        verifyNoInteractions(llm);
    }

    @Test
    void emptyDescriptionIsRejected() {
        DiagnosisAssistantService service = service(true);
        assertThatThrownBy(() -> service.suggest(new DiagnosisRequest(" ", null, null, null, null, null)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
