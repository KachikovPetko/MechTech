package bg.tuvarna.mechtech.ai;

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
    private final PartRepository parts = mock(PartRepository.class);
    private final DiagnosisRequest request = new DiagnosisRequest("Скърцат спирачките", null, null, null, null, null);

    private DiagnosisAssistantService service(boolean enabled) {
        when(parts.findAllByOrderByNameAsc()).thenReturn(List.of());
        return new DiagnosisAssistantService(new AiProperties(enabled, "http://localhost:11434/v1", "", "llama3.1:8b", 5),
                llm, fallback, parts, mock(CarService.class), mock(RepairOrderRepository.class), mock(EventLogService.class));
    }

    @Test
    void whenModelIsDownUsesKeywordFallback() {
        when(llm.suggest(any(), any())).thenThrow(new ResourceAccessException("Connection refused"));

        DiagnosisSuggestion s = service(true).suggest(request);

        assertThat(s.source()).isEqualTo("fallback");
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
