package com.example.demo.service;

import com.example.demo.DTO.DocumentInfoDTO;
import com.example.demo.DTO.PagedResponseDTO;
import com.example.demo.DTO.SearchDTO;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

@Service
public class DocumentSearchService {

    public PagedResponseDTO<DocumentInfoDTO> searchDocuments(SearchDTO search) {
        try {
            Path dirPath = Paths.get("generated-pdfs", "metadata");

            if (!Files.exists(dirPath)) {
                return new PagedResponseDTO<>(new ArrayList<>(), 0, 5, 0, 0);
            }

            List<DocumentInfoDTO> documents = new ArrayList<>();

            try (Stream<Path> paths = Files.list(dirPath)) {
                paths.filter(path -> path.toString().endsWith(".txt"))
                        .sorted(Comparator.reverseOrder())
                        .forEach(path -> {
                            try {
                                List<String> lines = Files.readAllLines(path);
                                Map<String, String> metadata = new HashMap<>();

                                for (String line : lines) {
                                    String[] parts = line.split("=", 2);
                                    if (parts.length == 2) {
                                        metadata.put(parts[0], parts[1]);
                                    }
                                }

                                String verificationCode = metadata.getOrDefault("verificationCode", "");
                                String employeeName = metadata.getOrDefault("employeeName", "");
                                String reason = metadata.getOrDefault("reason", "");
                                String issuedDate = metadata.getOrDefault("issuedDate", "");
                                String filePath = metadata.getOrDefault("filePath", "");
                                String documentType = metadata.getOrDefault("documentType", "");

                                boolean matchesDocumentType = isBlank(search.getDocumentType())
                                        || containsIgnoreCase(documentType, search.getDocumentType());

                                boolean matchesVerificationCode = isBlank(search.getVerificationCode())
                                        || containsIgnoreCase(verificationCode, search.getVerificationCode());

                                boolean matchesEmployeeName = isBlank(search.getEmployeeName())
                                        || containsIgnoreCase(employeeName, search.getEmployeeName());

                                boolean matchesReason = isBlank(search.getReason())
                                        || containsIgnoreCase(reason, search.getReason());

                                boolean matchesIssuedDate = isBlank(search.getIssuedDate())
                                        || containsIgnoreCase(issuedDate, search.getIssuedDate());

                                if (matchesDocumentType
                                        && matchesVerificationCode
                                        && matchesEmployeeName
                                        && matchesReason
                                        && matchesIssuedDate) {

                                    DocumentInfoDTO dto = new DocumentInfoDTO();
                                    dto.setVerificationCode(verificationCode);
                                    dto.setEmployeeName(employeeName);
                                    dto.setReason(reason);
                                    dto.setIssuedDate(issuedDate);
                                    dto.setFilePath(filePath);
                                    dto.setDocumentType(documentType);

                                    documents.add(dto);
                                }

                            } catch (Exception e) {
                                throw new RuntimeException("Failed to read metadata file: " + path, e);
                            }
                        });
            }

            int page = search.getPage() != null ? search.getPage() : 0;
            int size = search.getSize() != null ? search.getSize() : 5;

            int totalElements = documents.size();
            int fromIndex = page * size;
            int toIndex = Math.min(fromIndex + size, totalElements);

            List<DocumentInfoDTO> pagedContent;
            if (fromIndex >= totalElements) {
                pagedContent = new ArrayList<>();
            } else {
                pagedContent = documents.subList(fromIndex, toIndex);
            }

            int totalPages = totalElements == 0 ? 0 : (int) Math.ceil((double) totalElements / size);

            return new PagedResponseDTO<>(
                    pagedContent,
                    page,
                    size,
                    totalElements,
                    totalPages);

        } catch (Exception e) {
            throw new RuntimeException("Failed to search documents", e);
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private boolean containsIgnoreCase(String source, String target) {
        return source != null
                && target != null
                && source.toLowerCase().contains(target.toLowerCase());
    }
}