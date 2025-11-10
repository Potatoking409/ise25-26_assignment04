package de.seuhd.campuscoffee.domain.exceptions;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Exception thrown when an OpenStreetMap node does not contain the fields required to create a POS.
 */
public class OsmNodeMissingFieldsException extends RuntimeException {
    public OsmNodeMissingFieldsException(Long nodeId) {
        this(nodeId, List.of());
    }

    public OsmNodeMissingFieldsException(Long nodeId, Collection<String> missingFields) {
        super(buildMessage(nodeId, missingFields));
    }

    private static String buildMessage(Long nodeId, Collection<String> missingFields) {
        if (missingFields == null || missingFields.isEmpty()) {
            return "The OpenStreetMap node with ID " + nodeId + " does not have the required fields.";
        }

        String details = missingFields.stream()
                .sorted()
                .collect(Collectors.joining(", "));
        return "The OpenStreetMap node with ID " + nodeId + " is missing required fields: " + details + ".";
    }
}
