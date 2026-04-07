package com.example.demo.controller;

import com.example.demo.DTO.DocumentInfoDTO;
import com.example.demo.DTO.SickLeaveInfoDTO;
import com.example.demo.DTO.SickLeaveRequestDTO;
import com.example.demo.service.SickLeaveService;

import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/documents/sick-leave")
public class SickLeaveController {

    private final SickLeaveService sickLeaveService;

    public SickLeaveController(SickLeaveService sickLeaveService) {
        this.sickLeaveService = sickLeaveService;
    }

    @PostMapping("/generate")
    public ResponseEntity<byte[]> generateSickLeavePdf(@RequestBody SickLeaveRequestDTO request) {
        byte[] pdfBytes = sickLeaveService.generateSickLeavePdf(request);

        String fileName = "sick-leave.pdf";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + fileName)
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }

    @GetMapping("/verify/{verificationCode}")
    public ResponseEntity<String> verifyDocument(@PathVariable String verificationCode) {
        String html = sickLeaveService.buildVerifyPageHtml(verificationCode);

        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_HTML)
                .body(html);
    }

    @GetMapping("/verify/{verificationCode}/pdf")
    public ResponseEntity<byte[]> getVerifiedPdf(@PathVariable String verificationCode) {
        byte[] pdfBytes = sickLeaveService.getVerifiedPdfBytes(verificationCode);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=verified-document.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }

    @PostMapping("/search")
    public ResponseEntity<List<SickLeaveInfoDTO>> searchWarningLetters(@RequestBody SickLeaveInfoDTO search) {
        List<SickLeaveInfoDTO> results = sickLeaveService.searchSickLeaveDocuments(search);
        return ResponseEntity.ok(results);
    }
}