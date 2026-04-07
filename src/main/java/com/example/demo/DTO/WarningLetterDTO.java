package com.example.demo.DTO;

import java.time.LocalDate;

import com.example.demo.enums.WatermarkType;
import com.fasterxml.jackson.annotation.JsonFormat;

import lombok.Data;

@Data
public class WarningLetterDTO {

    private String verificationCode;
    private String employeeName;
    private String position;
    @JsonFormat(pattern = "dd.MM.yyyy")
    private LocalDate issueDate;
    private String reason;
    private String description;
    private String issuedBy;
    private String signatureImage;
    private WatermarkType watermarkType;
    private String watermarkText;
    private String watermarkImage;
    private String documentType;

    public WarningLetterDTO() {

    }
}
