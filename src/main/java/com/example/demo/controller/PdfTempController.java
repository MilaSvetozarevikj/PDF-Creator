package com.example.demo.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.example.demo.DTO.VacationRequestDTO;
import com.example.demo.service.PdfTempService;

@RestController
@RequestMapping("/api/pdf")
public class PdfTempController {

    private final PdfTempService pdfTempService;

    public PdfTempController(PdfTempService pdfTempService) {
        this.pdfTempService = pdfTempService;
    }

    @PostMapping("/vacation-request")
    public ResponseEntity<byte[]> generateVacationPdf(
            @RequestBody VacationRequestDTO request) {

        byte[] pdf = pdfTempService.generateVacationRequestPdf(
                request.getData(),
                request.getWatermarkType(),
                request.getWatermarkText(),
                request.getWatermarkImage(),
                request.getSignature());

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=vacation.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}