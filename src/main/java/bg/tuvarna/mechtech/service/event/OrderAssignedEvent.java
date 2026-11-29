package bg.tuvarna.mechtech.service.event;

public record OrderAssignedEvent(Long orderId, Long mechanicId) {
}
