package org.vulnfollowup.exception;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.vulnfollowup.dto.ErrorResponse;

import java.util.List;

/**
 * Convierte las excepciones de cualquier controlador en el formato comun { code, message, details }.
 * Los 401 y 403 los devuelve Spring Security (Parte 3).
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    // 400: algun campo del DTO no cumple sus anotaciones (@NotBlank...)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse validation(MethodArgumentNotValidException ex) {
        List<String> details = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .toList();
        return new ErrorResponse("VALIDATION_ERROR", "Datos no validos", details);
    }

    // 400: reglas de negocio que no se pueden poner con anotaciones
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse badRequest(IllegalArgumentException ex) {
        return new ErrorResponse("VALIDATION_ERROR", ex.getMessage(), List.of());
    }

    // 401: usuario o contraseña incorrectos en el login
    @ExceptionHandler(UnauthorizedException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ErrorResponse unauthorized(UnauthorizedException ex) {
        return new ErrorResponse("UNAUTHORIZED", ex.getMessage(), List.of());
    }

    // 404
    @ExceptionHandler(NotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResponse notFound(NotFoundException ex) {
        return new ErrorResponse("NOT_FOUND", ex.getMessage(), List.of());
    }

    // 409
    @ExceptionHandler(ConflictException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse conflict(ConflictException ex) {
        return new ErrorResponse("CONFLICT", ex.getMessage(), List.of());
    }

    // 409: dos peticiones modificaron la misma fila a la vez y @Version rechaza la segunda
    @ExceptionHandler(OptimisticLockingFailureException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse concurrentUpdate(OptimisticLockingFailureException ex) {
        return new ErrorResponse("CONCURRENT_UPDATE",
                "Otro usuario ha modificado este registro a la vez; vuelve a cargarlo e intentalo de nuevo", List.of());
    }
}
