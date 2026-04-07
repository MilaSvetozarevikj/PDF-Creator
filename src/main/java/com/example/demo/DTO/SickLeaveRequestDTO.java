package com.example.demo.DTO;

import java.time.LocalDate;

import com.example.demo.enums.WatermarkType;
import com.fasterxml.jackson.annotation.JsonFormat;

import lombok.Data;

@Data
public class SickLeaveRequestDTO {

    private String employeeName;
    private String department;
    @JsonFormat(pattern = "dd.MM.yyyy")
    private LocalDate startDate;
    @JsonFormat(pattern = "dd.MM.yyyy")
    private LocalDate endDate;
    private String reason;
    private String doctorNote;
    private String status;
    @JsonFormat(pattern = "dd.MM.yyyy")
    private LocalDate requestDate;
    private String signatureImage;
    private WatermarkType watermarkType;
    private String watermarkText;
    private String watermarkImage;

    public SickLeaveRequestDTO() {

    }
}
