package bg.tuvarna.mechtech.ai;

/** Входни данни за AI асистента - описанието от клиента + данни за колата. */
public record DiagnosisRequest(String problemDescription, String make, String model,
                               Integer productionYear, String engineType, Integer mileage) {

    public String carSummary() {
        StringBuilder sb = new StringBuilder();
        if (make != null) sb.append(make).append(' ');
        if (model != null) sb.append(model).append(' ');
        if (productionYear != null) sb.append("(").append(productionYear).append(") ");
        if (engineType != null && !engineType.isBlank()) sb.append("двигател ").append(engineType).append(' ');
        if (mileage != null) sb.append(", пробег ").append(mileage).append(" км");
        return sb.toString().trim();
    }
}
