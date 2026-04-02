package com.example.demo.DTO;

import lombok.Data;

@Data
public class DocumentInfoDTO {

    private String verificationCode;
    private String fullName;
    private String issuedDate;
    private String filePath;
    private String documentType;

    public DocumentInfoDTO() {
    }

    public DocumentInfoDTO(String verificationCode, String fullName, String issuedDate, String filePath,
            String documentType) {
        this.verificationCode = verificationCode;
        this.fullName = fullName;
        this.issuedDate = issuedDate;
        this.filePath = filePath;
        this.documentType = documentType;

    }

}