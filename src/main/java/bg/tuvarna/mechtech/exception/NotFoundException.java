package bg.tuvarna.mechtech.exception;

public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }

    public NotFoundException(String what, Object id) {
        super(what + " с идентификатор " + id + " не е намерен(а)");
    }
}
