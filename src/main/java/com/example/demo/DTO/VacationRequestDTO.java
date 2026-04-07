package com.example.demo.DTO;

import java.time.LocalDate;

import com.example.demo.enums.WatermarkType;
import com.fasterxml.jackson.annotation.JsonFormat;

import lombok.Data;

@Data
public class VacationRequestDTO {

    public VacationRequestDTO data;

    private String employeeName;
    private WatermarkType watermarkType;
    private String watermarkText;
    private String watermarkImage;
    private String signature;

    @JsonFormat(pattern = "dd.MM.yyyy")
    private LocalDate startDate;

    @JsonFormat(pattern = "dd.MM.yyyy")
    private LocalDate endDate;

    @JsonFormat(pattern = "dd.MM.yyyy")
    private LocalDate returnDate;

    private String workingDays;

}
