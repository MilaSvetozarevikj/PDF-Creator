package com.example.demo.DTO;

import com.example.demo.enums.WatermarkType;

import lombok.Data;

import java.time.LocalDate;

@Data
public class WorkFromHomeDTO {

    private String verificationCode;
    private String employeeName;
    private LocalDate requestDate;
    private LocalDate workFrom;
    private LocalDate workTo;
    private String reason;
    private String managerApproval;
    private String signatureImage;
    private WatermarkType watermarkType;
    private String watermarkText;
    private String watermarkImage;
    private String documentType;

    public WorkFromHomeDTO() {

    }

}