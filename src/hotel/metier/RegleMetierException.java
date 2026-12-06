package hotel.metier;

/** Exception levée lorsque une règle de gestion métier est violée. */
public class RegleMetierException extends Exception {
    public RegleMetierException(String message) {
        super(message);
    }
}
