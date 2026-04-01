package com.example.demo.controller;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.example.demo.DTO.VacationRequestDTO;
import com.example.demo.service.PdfTempService;

@RestController
@RequestMapping("/api/documents")
public class PdfTempController {

    private final PdfTempService pdfTempService;

    public PdfTempController(PdfTempService pdfTempService) {
        this.pdfTempService = pdfTempService;
    }

    @PostMapping("/generate")
    public ResponseEntity<byte[]> generateVacationPdf(
            @RequestBody VacationRequestDTO request) {

        byte[] pdfBytes = pdfTempService.generateVacationRequestPdf(request);

        return ResponseEntity.ok()
                .header("Content-Type", "application/pdf")
                .header("Content-Disposition", "attachment; filename=vacation-request.pdf")
                .body(pdfBytes);
    }

    @GetMapping("/verify/{code}")
    public ResponseEntity<?> verifyDocument(@PathVariable String code) {
        try {
            Path metadataPath = Paths.get("generated-pdfs", code + ".txt");

            if (!Files.exists(metadataPath)) {
                return ResponseEntity.status(404).body("Document not found");
            }

            List<String> lines = Files.readAllLines(metadataPath);

            String filePath = null;

            for (String line : lines) {
                String[] parts = line.split("=", 2);
                if (parts.length == 2 && parts[0].equals("filePath")) {
                    filePath = parts[1];
                    break;
                }
            }

            if (filePath == null || filePath.isBlank()) {
                return ResponseEntity.status(404).body("PDF path not found in metadata");
            }

            Path pdfPath = Paths.get(filePath);

            if (!Files.exists(pdfPath)) {
                return ResponseEntity.status(404).body("PDF file not found");
            }

            byte[] pdfBytes = Files.readAllBytes(pdfPath);

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_PDF_VALUE)
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "inline; filename=\"" + pdfPath.getFileName().toString() + "\"")
                    .body(pdfBytes);

        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error verifying document");
        }
    }

}
