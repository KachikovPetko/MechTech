package bg.tuvarna.mechtech.ai;

import bg.tuvarna.mechtech.exception.NotFoundException;
import bg.tuvarna.mechtech.model.Car;
import bg.tuvarna.mechtech.model.Part;
import bg.tuvarna.mechtech.model.RepairOrder;
import bg.tuvarna.mechtech.repository.PartRepository;
import bg.tuvarna.mechtech.repository.RepairOrderRepository;
import bg.tuvarna.mechtech.service.CarService;
import bg.tuvarna.mechtech.service.EventLogService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * AI асистент за диагностика.
 * Първо пита езиковия модел; ако той не е достъпен (няма Ollama, няма ключ, timeout,
 * невалиден отговор) - минава на резервния режим по ключови думи, за да не спира работата.
 */
@Service
public class DiagnosisAssistantService {

    private static final Logger log = LogManager.getLogger(DiagnosisAssistantService.class);

    private final AiProperties props;
    private final LlmDiagnosisProvider llmProvider;
    private final KeywordDiagnosisProvider fallbackProvider;
    private final PartRepository partRepository;
    private final CarService carService;
    private final RepairOrderRepository orderRepository;
    private final EventLogService eventLog;

    public DiagnosisAssistantService(AiProperties props,
                                     LlmDiagnosisProvider llmProvider,
                                     KeywordDiagnosisProvider fallbackProvider,
                                     PartRepository partRepository,
                                     CarService carService,
                                     RepairOrderRepository orderRepository,
                                     EventLogService eventLog) {
        this.props = props;
        this.llmProvider = llmProvider;
        this.fallbackProvider = fallbackProvider;
        this.partRepository = partRepository;
        this.carService = carService;
        this.orderRepository = orderRepository;
        this.eventLog = eventLog;
    }

    /** Предложение по свободно описание (при създаване на поръчка). */
    @Transactional(readOnly = true)
    public DiagnosisSuggestion suggest(String problemDescription, Long carId, Integer mileage) {
        DiagnosisRequest request;
        if (carId != null) {
            Car car = carService.findById(carId);
            request = new DiagnosisRequest(problemDescription, car.getMake(), car.getModel(),
                    car.getProductionYear(), car.getEngineType(), mileage != null ? mileage : car.getCurrentMileage());
        } else {
            request = new DiagnosisRequest(problemDescription, null, null, null, null, mileage);
        }
        return suggest(request);
    }

    /** Предложение за съществуваща поръчка - записва се към нея. */
    @Transactional
    public DiagnosisSuggestion suggestForOrder(Long orderId) {
        RepairOrder order = orderRepository.findDetailsById(orderId)
                .orElseThrow(() -> new NotFoundException("Поръчка", orderId));
        Car car = order.getCar();
        DiagnosisSuggestion suggestion = suggest(new DiagnosisRequest(order.getProblemDescription(), car.getMake(),
                car.getModel(), car.getProductionYear(), car.getEngineType(), order.getMileage()));
        order.setAiSuggestion(suggestion.toText());
        order.setAiSuggestedAt(LocalDateTime.now());
        return suggestion;
    }

    public DiagnosisSuggestion suggest(DiagnosisRequest request) {
        if (request.problemDescription() == null || request.problemDescription().isBlank()) {
            throw new IllegalArgumentException("Липсва описание на проблема");
        }
        List<Part> catalog = partRepository.findAllByOrderByNameAsc();
        DiagnosisSuggestion result;
        if (props.enabled()) {
            try {
                result = llmProvider.suggest(request, catalog);
            } catch (Exception ex) {
                log.warn("AI моделът не отговори ({}), минавам на резервния режим: {}",
                        props.model(), ex.getMessage());
                result = fallbackProvider.suggest(request, catalog);
            }
        } else {
            result = fallbackProvider.suggest(request, catalog);
        }
        eventLog.log("AI_SUGGESTION", result.source() + "/" + result.modelName() + " -> " + result.specialization()
                + ", " + result.priority() + ", " + result.durationMs() + " ms");
        return result;
    }

    public AiProperties settings() {
        return props;
    }
}
