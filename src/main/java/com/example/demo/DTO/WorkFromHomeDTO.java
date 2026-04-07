package com.example.demo.DTO;

import com.example.demo.enums.WatermarkType;
import com.fasterxml.jackson.annotation.JsonFormat;

import lombok.Data;

import java.time.LocalDate;

@Data
public class WorkFromHomeDTO {

    private String verificationCode;
    private String employeeName;
    @JsonFormat(pattern = "dd.MM.yyyy")
    private LocalDate requestDate;
    @JsonFormat(pattern = "dd.MM.yyyy")
    private LocalDate workFrom;
    @JsonFormat(pattern = "dd.MM.yyyy")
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