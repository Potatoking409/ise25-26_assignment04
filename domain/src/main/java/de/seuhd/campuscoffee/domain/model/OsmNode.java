package de.seuhd.campuscoffee.domain.model;

import lombok.Builder;
import lombok.Singular;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.Map;

/**
 * Represents an OpenStreetMap node with relevant Point of Sale information.
 * This is the domain model for OSM data before it is converted to a POS object.
 *
 * @param nodeId    The OpenStreetMap node ID.
 * @param latitude  The latitude of the node (if available).
 * @param longitude The longitude of the node (if available).
 * @param tags      A map of OSM tags describing the node.
 */
@Builder(toBuilder = true)
public record OsmNode(
        @NonNull Long nodeId,
        @Nullable Double latitude,
        @Nullable Double longitude,
        @NonNull @Singular Map<String, String> tags) {

    public OsmNode {
        tags = Map.copyOf(tags);
    }

    /**
     * Retrieves a tag value or {@code null} if the tag is not present.
     *
     * @param key the OSM tag key
     * @return the corresponding tag value, or null if absent
     */
    public @Nullable String tagValue(@NonNull String key) {
        return tags.get(key);
    }

    /**
     * Checks if a specific tag is present.
     *
     * @param key the OSM tag key
     * @return {@code true} if the tag exists, {@code false} otherwise
     */
    public boolean hasTag(@NonNull String key) {
        return tags.containsKey(key);
    }
}
