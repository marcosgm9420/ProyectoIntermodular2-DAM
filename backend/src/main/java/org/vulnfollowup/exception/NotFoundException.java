package org.vulnfollowup.exception;

/** Se lanza cuando no existe el recurso pedido. La API responde 404. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
