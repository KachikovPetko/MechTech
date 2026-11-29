package bg.tuvarna.mechtech.service.event;

/** Наличността на част падна до/под минималното ниво. */
public record LowStockEvent(Long partId) {
}
