package com.example.demo.DTO;

import lombok.Data;

@Data
public class SickLeaveInfoDTO {

    private String verificationCode;
    private String employeeName;
    private String reason;
    private String documentType;

    public SickLeaveInfoDTO() {
    }

    public SickLeaveInfoDTO(String verificationCode, String employeeName, String reason, String documentType) {
        this.verificationCode = verificationCode;
        this.employeeName = employeeName;
        this.reason = reason;
        this.documentType = documentType;
    }
}
