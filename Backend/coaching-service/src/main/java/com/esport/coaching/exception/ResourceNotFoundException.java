package com.esport.coaching.exception;

public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String what, Object id) {
        super(what + " introuvable : " + id);
    }
}