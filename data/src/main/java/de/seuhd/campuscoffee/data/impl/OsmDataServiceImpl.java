package de.seuhd.campuscoffee.data.impl;

import de.seuhd.campuscoffee.domain.exceptions.OsmNodeNotFoundException;
import de.seuhd.campuscoffee.domain.model.OsmNode;
import de.seuhd.campuscoffee.domain.ports.OsmDataService;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Service;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.IOException;
import java.io.StringReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * OSM import service.
 */
@Service
@Slf4j
class OsmDataServiceImpl implements OsmDataService {
    private static final String USER_AGENT = "CampusCoffee/0.0.1 (+https://github.com/se-ubt/ise25-26_campus-coffee)";
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final HttpClient httpClient;

    OsmDataServiceImpl() {
        this(HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(TIMEOUT)
                .build());
    }

    OsmDataServiceImpl(HttpClient httpClient) {
        this.httpClient = httpClient;
    }

    @Override
    public @NonNull OsmNode fetchNode(@NonNull Long nodeId) throws OsmNodeNotFoundException {
        log.info("Fetching OSM node {}", nodeId);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(String.format("https://api.openstreetmap.org/api/0.6/node/%d", nodeId)))
                .timeout(TIMEOUT)
                .header("Accept", "application/xml")
                .header("User-Agent", USER_AGENT)
                .GET()
                .build();

        HttpResponse<String> response;
        try {
            response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while fetching OSM node " + nodeId, e);
        } catch (IOException e) {
            throw new RuntimeException("I/O error while fetching OSM node " + nodeId, e);
        }

        if (response.statusCode() == 404 || response.statusCode() == 410) {
            throw new OsmNodeNotFoundException(nodeId);
        }
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new RuntimeException("Failed to fetch OSM node " + nodeId + ": HTTP " + response.statusCode());
        }

        return parseNode(nodeId, response.body());
    }

    private OsmNode parseNode(Long expectedNodeId, String xmlContent) {
        if (xmlContent == null || xmlContent.isBlank()) {
            throw new OsmNodeNotFoundException(expectedNodeId);
        }

        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        try {
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        } catch (ParserConfigurationException e) {
            log.warn("Unable to enable secure XML processing: {}", e.getMessage());
        }
        try {
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        } catch (IllegalArgumentException e) {
            log.warn("XML parser does not support external entity restrictions: {}", e.getMessage());
        }
        factory.setExpandEntityReferences(false);

        try {
            DocumentBuilder builder = factory.newDocumentBuilder();
            InputSource inputSource = new InputSource(new StringReader(xmlContent));
            org.w3c.dom.Document document = builder.parse(inputSource);
            document.getDocumentElement().normalize();

            org.w3c.dom.NodeList nodeList = document.getElementsByTagName("node");
            if (nodeList.getLength() == 0) {
                throw new OsmNodeNotFoundException(expectedNodeId);
            }

            org.w3c.dom.Element nodeElement = (org.w3c.dom.Element) nodeList.item(0);
            String idAttr = nodeElement.getAttribute("id");
            if (idAttr == null || idAttr.isBlank()) {
                throw new OsmNodeNotFoundException(expectedNodeId);
            }
            Long actualId = Long.parseLong(idAttr);
            if (!Objects.equals(actualId, expectedNodeId)) {
                log.debug("Fetched OSM node {} but response contains node {}", expectedNodeId, actualId);
            }

            Map<String, String> tags = new HashMap<>();
            org.w3c.dom.NodeList tagNodes = nodeElement.getElementsByTagName("tag");
            for (int i = 0; i < tagNodes.getLength(); i++) {
                org.w3c.dom.Element tagElement = (org.w3c.dom.Element) tagNodes.item(i);
                String key = tagElement.getAttribute("k");
                String value = tagElement.getAttribute("v");
                if (key != null && !key.isBlank() && value != null) {
                    tags.put(key, value);
                }
            }

            Double latitude = parseCoordinate(nodeElement.getAttribute("lat"));
            Double longitude = parseCoordinate(nodeElement.getAttribute("lon"));

            return OsmNode.builder()
                    .nodeId(actualId)
                    .latitude(latitude)
                    .longitude(longitude)
                    .tags(tags)
                    .build();
        } catch (ParserConfigurationException | SAXException | IOException e) {
            throw new RuntimeException("Failed to parse OSM node " + expectedNodeId, e);
        }
    }

    private Double parseCoordinate(String coordinate) {
        if (coordinate == null || coordinate.isBlank()) {
            return null;
        }
        try {
            return Double.valueOf(coordinate);
        } catch (NumberFormatException e) {
            log.debug("Unable to parse coordinate value '{}': {}", coordinate, e.getMessage());
            return null;
        }
    }
}
