package org.vulnfollowup.exception;

/** Credenciales incorrectas en el login (se responde 401). */
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
