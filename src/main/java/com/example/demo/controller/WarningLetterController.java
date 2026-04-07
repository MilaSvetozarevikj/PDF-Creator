package com.example.demo.controller;

import com.example.demo.DTO.DocumentInfoDTO;
import com.example.demo.DTO.WarningLetterDTO;
import com.example.demo.DTO.WarningLetterInfoDTO;
import com.example.demo.DTO.WorkFromHomeDTO;
import com.example.demo.DTO.WorkFromHomeInfoDTO;
import com.example.demo.service.WarningLetterService;

import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/documents/warning-letter")
public class WarningLetterController {

    private final WarningLetterService warningLetterService;

    public WarningLetterController(WarningLetterService warningLetterService) {
        this.warningLetterService = warningLetterService;
    }

    @PostMapping("/generate")
    public ResponseEntity<byte[]> generateWarningLetter(@RequestBody WarningLetterDTO request) {

        byte[] pdfBytes = warningLetterService.generateWarningLetterPdf(request);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=warning-letter.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }

    @GetMapping("/verify/{verificationCode}")
    public ResponseEntity<String> verifyDocument(@PathVariable String verificationCode) {
        String html = warningLetterService.buildVerifyPageHtml(verificationCode);

        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_HTML)
                .body(html);
    }

    @GetMapping("/verify/{verificationCode}/pdf")
    public ResponseEntity<byte[]> getVerifiedPdf(@PathVariable String verificationCode) {
        byte[] pdfBytes = warningLetterService.getVerifiedPdfBytes(verificationCode);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=verified-document.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }

    @PostMapping("/search")
    public List<WarningLetterInfoDTO> search(@RequestBody WarningLetterInfoDTO search) {
        return warningLetterService.searchWarningLetterDocuments(search);
    }
}