package bg.tuvarna.mechtech.service.event;

/** Механикът поиска повече бройки от наличните за конкретна поръчка. */
public record PartShortageEvent(Long partId, Long orderId, int requested, int available) {
}
