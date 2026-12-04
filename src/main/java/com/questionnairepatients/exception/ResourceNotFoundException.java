package com.questionnairepatients.exception;

/**
 * Exception levée lorsqu'une ressource demandée, comme un patient ou une participation, est introuvable.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

}