package bg.tuvarna.mechtech.api;

import bg.tuvarna.mechtech.ai.DiagnosisAssistantService;
import bg.tuvarna.mechtech.ai.DiagnosisSuggestion;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** AI асистент - вика се от формата за нова поръчка (JavaScript) и от външни клиенти. */
@RestController
@RequestMapping("/api/ai")
public class AiApiController {

    private final DiagnosisAssistantService assistant;

    public AiApiController(DiagnosisAssistantService assistant) {
        this.assistant = assistant;
    }

    public record DiagnoseRequest(@NotBlank @Size(max = 4000) String problemDescription, Long carId, Integer mileage) {
    }

    @PostMapping("/diagnose")
    public DiagnosisSuggestion diagnose(@Valid @RequestBody DiagnoseRequest request) {
        return assistant.suggest(request.problemDescription(), request.carId(), request.mileage());
    }

    @GetMapping("/status")
    public Map<String, Object> status() {
        var s = assistant.settings();
        var c = assistant.classifierSettings();
        return Map.of("enabled", s.enabled(), "model", s.model(), "baseUrl", s.baseUrl(),
                "classifierEnabled", c.enabled(), "classifierMinConfidence", c.minConfidence());
    }
}
