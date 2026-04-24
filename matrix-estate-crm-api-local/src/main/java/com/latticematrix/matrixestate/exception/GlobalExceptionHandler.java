package com.latticematrix.matrixestate.exception;

import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.WebRequest;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // -------------------------------------------------------------------------
    // Resource Not Found Handler (404)
    // -------------------------------------------------------------------------
    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ErrorDetails> handleEntityNotFoundException(EntityNotFoundException ex, WebRequest request) {
        ErrorDetails errorDetails = new ErrorDetails(
                LocalDateTime.now(),
                ex.getMessage(),
                request.getDescription(false));
        return new ResponseEntity<>(errorDetails, HttpStatus.NOT_FOUND);
    }

    // -------------------------------------------------------------------------
    // Bad Request / Illegal Argument Handler (400)
    // -------------------------------------------------------------------------
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorDetails> handleIllegalArgumentException(IllegalArgumentException ex, WebRequest request) {
        ErrorDetails errorDetails = new ErrorDetails(
                LocalDateTime.now(),
                ex.getMessage(),
                request.getDescription(false));
        return new ResponseEntity<>(errorDetails, HttpStatus.BAD_REQUEST);
    }

    // -------------------------------------------------------------------------
    // Illegal State Handler (409)
    // ADDED: Handles cases where user state prevents action (e.g., has active leads)
    // -------------------------------------------------------------------------
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorDetails> handleIllegalStateException(IllegalStateException ex, WebRequest request) {
        ErrorDetails errorDetails = new ErrorDetails(
                LocalDateTime.now(),
                ex.getMessage(), // Passes the specific "Cannot deactivate user..." message
                request.getDescription(false));
        return new ResponseEntity<>(errorDetails, HttpStatus.CONFLICT);
    }

    // -------------------------------------------------------------------------
    // Security / Account Status Handler (401/403)
    // -------------------------------------------------------------------------
    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<ErrorDetails> handleDisabledException(DisabledException ex, WebRequest request) {
        ErrorDetails errorDetails = new ErrorDetails(
                LocalDateTime.now(),
                "Your account is currently inactive. Please contact the administrator.",
                request.getDescription(false));
        return new ResponseEntity<>(errorDetails, HttpStatus.UNAUTHORIZED);
    }

    // -------------------------------------------------------------------------
    // Database Integrity & Unique Constraint Handler (400)
    // Intercepts SQL errors to provide user-friendly messages for duplicates.
    // -------------------------------------------------------------------------
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorDetails> handleDataIntegrityViolationException(DataIntegrityViolationException ex, WebRequest request) {

        String userMessage = "Unable to save data. A record with this information already exists.";

        // Attempt to extract the specific root cause message from the database driver
        if (ex.getMostSpecificCause() != null) {
            String rootMsg = ex.getMostSpecificCause().getMessage();

            if (rootMsg != null) {
                String lowerMsg = rootMsg.toLowerCase();

                if (lowerMsg.contains("duplicate entry")) {
                    if (lowerMsg.contains("phone")) {
                        userMessage = "This phone number is already registered in the system.";
                    } else if (lowerMsg.contains("email")) {
                        userMessage = "This email address is already in use.";
                    } else if (lowerMsg.contains("aadhar")) {
                        userMessage = "This Aadhar ID is already associated with another record.";
                    } else if (lowerMsg.contains("username")) {
                        userMessage = "This username is already taken.";
                    }
                }
            }
        }

        ErrorDetails errorDetails = new ErrorDetails(
                LocalDateTime.now(),
                userMessage,
                request.getDescription(false));

        return new ResponseEntity<>(errorDetails, HttpStatus.BAD_REQUEST);
    }

    // -------------------------------------------------------------------------
    // DTO Validation Handler (@Valid) (400)
    // Returns a map of field names and error messages.
    // -------------------------------------------------------------------------
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Object> handleValidationExceptions(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();

        ex.getBindingResult().getFieldErrors().forEach(error ->
                errors.put(error.getField(), error.getDefaultMessage()));

        return new ResponseEntity<>(errors, HttpStatus.BAD_REQUEST);
    }

    // -------------------------------------------------------------------------
    // JPA/Hibernate Constraint Violation Handler (400)
    // -------------------------------------------------------------------------
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorDetails> handleConstraintViolationException(ConstraintViolationException ex, WebRequest request) {

        // Extract the first available validation message
        String cleanMessage = ex.getConstraintViolations()
                .stream()
                .map(ConstraintViolation::getMessage)
                .findFirst()
                .orElse("Invalid data format provided.");

        ErrorDetails errorDetails = new ErrorDetails(
                LocalDateTime.now(),
                cleanMessage,
                request.getDescription(false));

        return new ResponseEntity<>(errorDetails, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler({AuthenticationException.class, BadCredentialsException.class})
    public ResponseEntity<ErrorDetails> handleAuthenticationException(Exception ex, WebRequest request) {

        // We purposefully keep the message vague ("Invalid username or password")
        // for security, so attackers can't guess which usernames exist.
        ErrorDetails errorDetails = new ErrorDetails(
                LocalDateTime.now(),
                "Invalid username or password.",
                request.getDescription(false));

        return new ResponseEntity<>(errorDetails, HttpStatus.UNAUTHORIZED);
    }

    // -------------------------------------------------------------------------
    // Global Exception Fallback (500)
    // -------------------------------------------------------------------------
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorDetails> handleGlobalException(Exception ex, WebRequest request) {
        // Log the full stack trace internally for debugging purposes
        logger.error("An unexpected error occurred: ", ex);

        // Return a generic safe message to the client to prevent information leakage
        ErrorDetails errorDetails = new ErrorDetails(
                LocalDateTime.now(),
                "An internal server error occurred. Please contact support.",
                request.getDescription(false));

        return new ResponseEntity<>(errorDetails, HttpStatus.INTERNAL_SERVER_ERROR);
    }
}