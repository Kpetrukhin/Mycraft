package javax.microedition.rms;

public class RecordStoreFullException extends Exception {
    public RecordStoreFullException() {
        super("RecordStore full");
    }

    public RecordStoreFullException(String message) {
        super(message);
    }
}
