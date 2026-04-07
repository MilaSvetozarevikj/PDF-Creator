package com.example.demo.controller;

import com.example.demo.DTO.DocumentInfoDTO;
import com.example.demo.DTO.PagedResponseDTO;
import com.example.demo.DTO.SearchDTO;
import com.example.demo.service.DocumentSearchService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/document-search")
public class DocumentSearchController {

    private final DocumentSearchService documentSearchService;

    public DocumentSearchController(DocumentSearchService documentSearchService) {
        this.documentSearchService = documentSearchService;
    }

    @PostMapping("/search")
    public ResponseEntity<PagedResponseDTO<DocumentInfoDTO>> searchDocuments(@RequestBody SearchDTO search) {
        return ResponseEntity.ok(documentSearchService.searchDocuments(search));
    }
}