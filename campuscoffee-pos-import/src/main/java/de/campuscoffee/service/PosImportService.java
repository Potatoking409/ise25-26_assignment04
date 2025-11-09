package de.campuscoffee.service;

import de.campuscoffee.model.Pos;
import de.campuscoffee.repository.PosRepository;
import de.campuscoffee.osm.OsmParser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import javax.transaction.Transactional;
import java.util.List;

@Service
public class PosImportService {

    private final PosRepository posRepository;
    private final OsmParser osmParser;

    @Autowired
    public PosImportService(PosRepository posRepository, OsmParser osmParser) {
        this.posRepository = posRepository;
        this.osmParser = osmParser;
    }

    @Transactional
    public void importPosData(String osmXmlData) {
        List<Pos> posList = osmParser.parseOsmData(osmXmlData);
        posRepository.saveAll(posList);
    }

    public String importPosFromOsm(String osmNodeId) {
        try {
            // Construct the OSM API URL for the node
            String osmApiUrl = String.format("https://api.openstreetmap.org/api/0.6/node/%s", osmNodeId);

            // Use RestTemplate to fetch the OSM XML data
            RestTemplate restTemplate = new RestTemplate();
            String osmXmlData = restTemplate.getForObject(osmApiUrl, String.class);

            if (osmXmlData == null) {
                throw new RuntimeException("Failed to fetch OSM data for node: " + osmNodeId);
            }

            // Parse and save the POS data
            List<Pos> posList = osmParser.parseOsmData(osmXmlData);
            posRepository.saveAll(posList);

            return "Successfully imported POS from OSM node: " + osmNodeId;
        } catch (Exception e) {
            throw new RuntimeException("Failed to import POS: " + e.getMessage(), e);
        }
    }
}