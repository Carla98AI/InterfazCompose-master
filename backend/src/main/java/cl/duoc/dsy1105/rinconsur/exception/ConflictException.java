package cl.duoc.dsy1105.rinconsur.exception;

/** 409: la operacion no calza con el estado actual de los datos. */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) { super(message); }
}
