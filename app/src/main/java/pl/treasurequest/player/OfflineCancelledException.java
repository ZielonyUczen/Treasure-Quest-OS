package pl.treasurequest.player;

/** Przerwanie pobrania (użytkownik lub anulowanie); nie jest błędem danych. */
final class OfflineCancelledException extends OfflineException {
    OfflineCancelledException() { super("Pobieranie anulowano"); }
}