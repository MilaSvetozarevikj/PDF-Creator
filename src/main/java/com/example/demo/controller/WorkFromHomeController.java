package com.example.demo.controller;

import com.example.demo.DTO.DocumentInfoDTO;
import com.example.demo.DTO.WorkFromHomeDTO;
import com.example.demo.DTO.WorkFromHomeInfoDTO;
import com.example.demo.service.WorkFromHomeService;

import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/documents/work-from-home")
public class WorkFromHomeController {

    private final WorkFromHomeService workFromHomeService;

    public WorkFromHomeController(WorkFromHomeService workFromHomeService) {
        this.workFromHomeService = workFromHomeService;
    }

    @PostMapping("/generate")
    public ResponseEntity<byte[]> generateWorkFromHome(@RequestBody WorkFromHomeDTO request) {

        byte[] pdfBytes = workFromHomeService.generateWorkFromHomePdf(request);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=work-from-home.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }

    @GetMapping("/verify/{verificationCode}")
    public ResponseEntity<String> verifyDocument(@PathVariable String verificationCode) {
        String html = workFromHomeService.buildVerifyPageHtml(verificationCode);

        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_HTML)
                .body(html);
    }

    @GetMapping("/verify/{verificationCode}/pdf")
    public ResponseEntity<byte[]> getVerifiedPdf(@PathVariable String verificationCode) {
        byte[] pdfBytes = workFromHomeService.getVerifiedPdfBytes(verificationCode);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=verified-document.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }

    @PostMapping("/search")
    public List<WorkFromHomeInfoDTO> search(@RequestBody WorkFromHomeInfoDTO search) {
        return workFromHomeService.searchWorkFromHomeDocuments(search);
    }
}