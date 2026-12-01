package com.lifegrid.exception;

/** Thrown when a record does not exist or belongs to another user (deliberately indistinguishable). */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String what) {
        super(what + " not found");
    }
}
