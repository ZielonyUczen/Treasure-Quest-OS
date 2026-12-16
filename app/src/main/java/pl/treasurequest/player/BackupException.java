package pl.treasurequest.player;

/** Failed backup operation with a stable machine-readable code and a Polish message. */
final class BackupException extends Exception {
    final String code;

    BackupException(String code, String message) {
        super(message);
        this.code = code;
    }
}