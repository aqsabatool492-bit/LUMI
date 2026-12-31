package com.lumi.assistant.common;

/** Thrown when a requested resource does not exist (mapped to HTTP 404). */
public class ResourceNotFoundException extends RuntimeException {

    private final String resource;
    private final String identifier;

    public ResourceNotFoundException(String resource, Object identifier) {
        super(resource + " not found: " + identifier);
        this.resource = resource;
        this.identifier = identifier == null ? null : String.valueOf(identifier);
    }

    public String getResource() { return resource; }
    public String getIdentifier() { return identifier; }
}
