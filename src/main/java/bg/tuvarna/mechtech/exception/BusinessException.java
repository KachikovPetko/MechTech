package bg.tuvarna.mechtech.exception;

/** Грешка в бизнес логиката - съобщението се показва директно на потребителя. */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}
