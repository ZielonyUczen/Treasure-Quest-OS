package pl.treasurequest.player;

/** Błąd danych lub instalacji pakietu. Komunikaty są dla użytkownika (polski). */
class OfflineException extends Exception {
    OfflineException(String message) { super(message); }
    OfflineException(String message, Throwable cause) { super(message, cause); }
}