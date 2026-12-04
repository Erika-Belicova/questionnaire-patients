package com.questionnairepatients.exception;

/**
 * Exception levée lorsqu'une opération ne peut pas être effectuée en raison de l'état
 * actuel d'une ressource, par exemple la suppression d'un patient qui a encore des participations.
 */
public class ResourceConflictException extends RuntimeException {

    public ResourceConflictException(String message) {
        super(message);
    }

}