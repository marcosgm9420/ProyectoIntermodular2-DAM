package org.vulnfollowup.exception;

/**
 * Se lanza cuando la peticion es correcta pero choca con el estado actual
 * (cambio de estado no permitido, codigo duplicado...). La API responde 409.
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
