package com.example.demo.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import com.example.demo.DTO.DocumentInfoDTO;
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
    public ResponseEntity<byte[]> generateVacationPdf(@RequestBody VacationRequestDTO request) {
        byte[] pdfBytes = pdfTempService.generateVacationRequestPdf(request);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_PDF_VALUE)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=vacation-request.pdf")
                .body(pdfBytes);
    }

    @GetMapping("/verify/{code}")
    public ResponseEntity<String> verifyDocumentPage(@PathVariable String code) {
        String html = pdfTempService.buildVerifyPageHtml(code);

        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_HTML)
                .body(html);
    }

    @GetMapping(value = "/verify/{code}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> getVerifiedPdf(@PathVariable String code) {
        byte[] pdfBytes = pdfTempService.getVerifiedPdfBytes(code);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_PDF_VALUE)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"verified-document.pdf\"")
                .body(pdfBytes);
    }

    @PostMapping("/search")
    public ResponseEntity<List<DocumentInfoDTO>> searchDocuments(
            @RequestBody DocumentInfoDTO infoDTO) {

        List<DocumentInfoDTO> result = pdfTempService.searchDocuments(infoDTO);
        return ResponseEntity.ok(result);
    }
}