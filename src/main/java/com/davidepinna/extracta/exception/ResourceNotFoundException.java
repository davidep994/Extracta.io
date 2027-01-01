package com.davidepinna.extracta.exception;

public class ResourceNotFoundException extends RuntimeException {
    public String getResourceName() { return "ExtractionTask"; }
    public String getFieldName() { return "id"; }
    public Object getFieldValue() { return fieldValue; }

    private final Object fieldValue;

    public ResourceNotFoundException(Object fieldValue) {
        super(String.format("Task no encontrada con id: '%s'", fieldValue));
        this.fieldValue = fieldValue;
    }
}