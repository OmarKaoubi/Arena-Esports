package com.esport.recruitment_service.exception;

/** Rôle correct, mais l'offre ou la candidature est à quelqu'un d'autre (403). */
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) {
        super(message);
    }
}
