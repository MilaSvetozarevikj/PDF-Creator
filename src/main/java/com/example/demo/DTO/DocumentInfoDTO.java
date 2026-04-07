package com.example.demo.DTO;

import lombok.Data;

@Data
public class DocumentInfoDTO {

    private String verificationCode;
    private String employeeName;
    private String reason;
    private String issuedDate;
    private String filePath;
    private String documentType;

    public DocumentInfoDTO() {
    }

    public DocumentInfoDTO(String verificationCode, String employeeName, String reason, String issuedDate,
            String filePath,
            String documentType) {
        this.verificationCode = verificationCode;
        this.employeeName = employeeName;
        this.reason = reason;
        this.issuedDate = issuedDate;
        this.filePath = filePath;
        this.documentType = documentType;

    }

}