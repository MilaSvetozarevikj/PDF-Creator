package com.example.demo.DTO;

import lombok.Data;

@Data
public class WarningLetterInfoDTO {

    private String verificationCode;
    private String employeeName;
    private String position;
    private String reason;
    private String documentType;

    public WarningLetterInfoDTO() {
    }

    public WarningLetterInfoDTO(String verificationCode, String employeeName, String position, String reason,
            String documentType) {
        this.verificationCode = verificationCode;
        this.employeeName = employeeName;
        this.position = position;
        this.reason = reason;
        this.documentType = documentType;
    }
}
