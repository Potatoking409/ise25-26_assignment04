package de.campuscoffee.controller;

import de.campuscoffee.dto.PosDto;
import de.campuscoffee.service.PosImportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/pos-import")
public class PosImportController {

    private final PosImportService posImportService;

    @Autowired
    public PosImportController(PosImportService posImportService) {
        this.posImportService = posImportService;
    }

    @PostMapping
    public ResponseEntity<String> importPosData(@RequestBody String osmData) {
        posImportService.importPosData(osmData);
        return ResponseEntity.ok("POS data imported successfully");
    }

    @GetMapping("/status")
    public ResponseEntity<String> getImportStatus() {
        String status = posImportService.getImportStatus();
        return ResponseEntity.ok(status);
    }
}