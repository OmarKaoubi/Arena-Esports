package com.esport.coaching.exception;

/** Un microservice appelé en synchrone (Profile, Payment) ne répond pas → 503. */
public class ServiceUnavailableException extends RuntimeException {

    public ServiceUnavailableException(String message) {
        super(message);
    }
}