package cl.duoc.dsy1105.rinconsur.exception;

/** 404: el probador o el registro pedido no existe. */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) { super(message); }
}
