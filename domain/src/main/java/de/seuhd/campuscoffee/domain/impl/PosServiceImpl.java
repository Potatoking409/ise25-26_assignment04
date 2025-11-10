package de.seuhd.campuscoffee.domain.impl;

import de.seuhd.campuscoffee.domain.exceptions.DuplicatePosNameException;
import de.seuhd.campuscoffee.domain.exceptions.OsmNodeMissingFieldsException;
import de.seuhd.campuscoffee.domain.exceptions.OsmNodeNotFoundException;
import de.seuhd.campuscoffee.domain.model.CampusType;
import de.seuhd.campuscoffee.domain.model.OsmNode;
import de.seuhd.campuscoffee.domain.model.Pos;
import de.seuhd.campuscoffee.domain.exceptions.PosNotFoundException;
import de.seuhd.campuscoffee.domain.model.PosType;
import de.seuhd.campuscoffee.domain.ports.OsmDataService;
import de.seuhd.campuscoffee.domain.ports.PosDataService;
import de.seuhd.campuscoffee.domain.ports.PosService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Implementation of the POS service that handles business logic related to POS entities.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PosServiceImpl implements PosService {
    private final PosDataService posDataService;
    private final OsmDataService osmDataService;

    private static final Map<String, PosType> AMENITY_TYPE_MAPPING = Map.ofEntries(
            Map.entry("cafe", PosType.CAFE),
            Map.entry("coffee_shop", PosType.CAFE),
            Map.entry("restaurant", PosType.CAFETERIA),
            Map.entry("fast_food", PosType.CAFETERIA),
            Map.entry("canteen", PosType.CAFETERIA),
            Map.entry("food_court", PosType.CAFETERIA),
            Map.entry("cafetaria", PosType.CAFETERIA), // typo handling
            Map.entry("vending_machine", PosType.VENDING_MACHINE),
            Map.entry("vending", PosType.VENDING_MACHINE)
    );

    private static final Map<String, PosType> SHOP_TYPE_MAPPING = Map.of(
            "bakery", PosType.BAKERY,
            "coffee", PosType.CAFE,
            "tea", PosType.CAFE,
            "kiosk", PosType.CAFE
    );

    private static final Set<Integer> ALTSTADT_POSTAL_CODES = Set.of(69117);
    private static final Set<Integer> INF_POSTAL_CODES = Set.of(69120, 69121);
    private static final Set<Integer> BERGHEIM_POSTAL_CODES = Set.of(69115, 69123, 69124, 69126);

    private static final Map<CampusType, Set<String>> CAMPUS_SUBURBS = Map.of(
            CampusType.ALTSTADT, Set.of("altstadt"),
            CampusType.BERGHEIM, Set.of("bergheim"),
            CampusType.INF, Set.of("neuenheimer feld", "neuenheim", "campus neuenheimer feld", "inf")
    );

    @Override
    public void clear() {
        log.warn("Clearing all POS data");
        posDataService.clear();
    }

    @Override
    public @NonNull List<Pos> getAll() {
        log.debug("Retrieving all POS");
        return posDataService.getAll();
    }

    @Override
    public @NonNull Pos getById(@NonNull Long id) throws PosNotFoundException {
        log.debug("Retrieving POS with ID: {}", id);
        return posDataService.getById(id);
    }

    @Override
    public @NonNull Pos upsert(@NonNull Pos pos) throws PosNotFoundException {
        if (pos.id() == null) {
            // Create new POS
            log.info("Creating new POS: {}", pos.name());
            return performUpsert(pos);
        } else {
            // Update existing POS
            log.info("Updating POS with ID: {}", pos.id());
            // POS ID must be set
            Objects.requireNonNull(pos.id());
            // POS must exist in the database before the update
            posDataService.getById(pos.id());
            return performUpsert(pos);
        }
    }

    @Override
    public @NonNull Pos importFromOsmNode(@NonNull Long nodeId) throws OsmNodeNotFoundException {
        log.info("Importing POS from OpenStreetMap node {}...", nodeId);

        // Fetch the OSM node data using the port
        OsmNode osmNode = osmDataService.fetchNode(nodeId);

        Pos savedPos = upsert(convertOsmNodeToPos(osmNode));
        log.info("Successfully imported POS '{}' from OSM node {}", savedPos.name(), nodeId);

        return savedPos;
    }

    private @NonNull Pos convertOsmNodeToPos(@NonNull OsmNode osmNode) {
        Map<String, String> tags = osmNode.tags();
        List<String> missingFields = new ArrayList<>();

        String name = trimToNull(tags.get("name"));
        if (name == null) {
            missingFields.add("name");
        }

        String street = trimToNull(tags.get("addr:street"));
        if (street == null) {
            missingFields.add("addr:street");
        }

        String houseNumber = trimToNull(tags.get("addr:housenumber"));
        if (houseNumber == null) {
            missingFields.add("addr:housenumber");
        }

        String city = trimToNull(tags.get("addr:city"));
        if (city == null) {
            missingFields.add("addr:city");
        }

        String postalCodeValue = trimToNull(tags.get("addr:postcode"));
        if (postalCodeValue == null) {
            missingFields.add("addr:postcode");
        }

        if (!missingFields.isEmpty()) {
            throw new OsmNodeMissingFieldsException(osmNode.nodeId(), missingFields);
        }

        Integer postalCode;
        try {
            postalCode = Integer.valueOf(Objects.requireNonNull(postalCodeValue));
        } catch (NumberFormatException ex) {
            throw new OsmNodeMissingFieldsException(osmNode.nodeId(), List.of("addr:postcode"));
        }

        PosType type = determinePosType(osmNode);
        CampusType campus = determineCampus(osmNode, postalCode);

        String description = Optional.ofNullable(trimToNull(tags.get("description")))
                .or(() -> Optional.ofNullable(trimToNull(tags.get("note"))))
                .or(() -> Optional.ofNullable(buildDescriptionFromTags(osmNode)))
                .orElse(String.format("Imported from OpenStreetMap (node %d)", osmNode.nodeId()));

        return Pos.builder()
                .name(Objects.requireNonNull(name))
                .description(description)
                .type(type)
                .campus(campus)
                .street(Objects.requireNonNull(street))
                .houseNumber(Objects.requireNonNull(houseNumber))
                .postalCode(postalCode)
                .city(Objects.requireNonNull(city))
                .build();
    }

    /**
     * Performs the actual upsert operation with consistent error handling and logging.
     * Database constraint enforces name uniqueness - data layer will throw DuplicatePosNameException if violated.
     * JPA lifecycle callbacks (@PrePersist/@PreUpdate) set timestamps automatically.
     *
     * @param pos the POS to upsert
     * @return the persisted POS with updated ID and timestamps
     * @throws DuplicatePosNameException if a POS with the same name already exists
     */
    private @NonNull Pos performUpsert(@NonNull Pos pos) throws DuplicatePosNameException {
        try {
            Pos upsertedPos = posDataService.upsert(pos);
            log.info("Successfully upserted POS with ID: {}", upsertedPos.id());
            return upsertedPos;
        } catch (DuplicatePosNameException e) {
            log.error("Error upserting POS '{}': {}", pos.name(), e.getMessage());
            throw e;
        }
    }

    private PosType determinePosType(OsmNode osmNode) {
        Map<String, String> tags = osmNode.tags();
        String amenity = trimToNull(tags.get("amenity"));
        if (amenity != null) {
            PosType mapped = AMENITY_TYPE_MAPPING.get(amenity.toLowerCase(Locale.ROOT));
            if (mapped != null) {
                if (mapped == PosType.VENDING_MACHINE) {
                    String vending = trimToNull(tags.get("vending"));
                    if (vending != null && !vending.toLowerCase(Locale.ROOT).contains("coffee")
                            && !vending.toLowerCase(Locale.ROOT).contains("drink")
                            && !vending.toLowerCase(Locale.ROOT).contains("beverage")) {
                        log.debug("OSM node {} tagged as vending machine without beverage indications (vending={}).", osmNode.nodeId(), vending);
                    }
                }
                return mapped;
            }
        }

        String shop = trimToNull(tags.get("shop"));
        if (shop != null) {
            PosType mapped = SHOP_TYPE_MAPPING.get(shop.toLowerCase(Locale.ROOT));
            if (mapped != null) {
                return mapped;
            }
        }

        throw new OsmNodeMissingFieldsException(osmNode.nodeId(), List.of("amenity|shop"));
    }

    private CampusType determineCampus(OsmNode osmNode, Integer postalCode) {
        if (ALTSTADT_POSTAL_CODES.contains(postalCode)) {
            return CampusType.ALTSTADT;
        }
        if (INF_POSTAL_CODES.contains(postalCode)) {
            return CampusType.INF;
        }
        if (BERGHEIM_POSTAL_CODES.contains(postalCode)) {
            return CampusType.BERGHEIM;
        }

        String suburb = firstAvailableTagLowerCase(osmNode, "addr:suburb", "addr:neighbourhood", "is_in:district", "is_in");
        if (suburb != null) {
            for (Map.Entry<CampusType, Set<String>> entry : CAMPUS_SUBURBS.entrySet()) {
                if (entry.getValue().contains(suburb)) {
                    return entry.getKey();
                }
            }
        }

        throw new OsmNodeMissingFieldsException(osmNode.nodeId(), List.of("campus"));
    }

    private String buildDescriptionFromTags(OsmNode osmNode) {
        String cuisine = trimToNull(osmNode.tagValue("cuisine"));
        if (cuisine != null) {
            return "Cuisine: " + cuisine;
        }

        String website = trimToNull(osmNode.tagValue("website"));
        if (website != null) {
            return "Website: " + website;
        }

        String amenity = trimToNull(osmNode.tagValue("amenity"));
        if (amenity != null) {
            return "Amenity: " + amenity;
        }

        String shop = trimToNull(osmNode.tagValue("shop"));
        if (shop != null) {
            return "Shop type: " + shop;
        }

        return null;
    }

    private String firstAvailableTagLowerCase(OsmNode osmNode, String... keys) {
        for (String key : keys) {
            String value = trimToNull(osmNode.tagValue(key));
            if (value != null) {
                return value.toLowerCase(Locale.ROOT);
            }
        }
        return null;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
