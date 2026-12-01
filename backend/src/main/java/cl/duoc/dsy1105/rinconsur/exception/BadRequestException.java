package cl.duoc.dsy1105.rinconsur.exception;

/** 400: los datos recibidos no cumplen una regla del negocio. */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) { super(message); }
}
