package com.example.demo.DTO;

import lombok.Data;

@Data
public class SearchDTO {

    private String documentType;

    private String verificationCode;
    private String employeeName;
    private String reason;
    private String issuedDate;
    private String filePath;

    // sick leave
    private String department;

    // warning letter
    private String position;
    private String issuedBy;

    // work from home
    private String managerApproval;

    // page
    private Integer page = 0;
    private Integer size = 3;

    public SearchDTO() {

    }

    public SearchDTO(String documentType, String verificationCode, String employeeName, String reason,
            String issuedDate, String filePath,
            String department, String position, String issuedBy, String managerApproval) {
        this.documentType = documentType;
        this.verificationCode = verificationCode;
        this.employeeName = employeeName;
        this.reason = reason;
        this.issuedDate = issuedDate;
        this.filePath = filePath;
        this.department = department;
        this.position = position;
        this.issuedBy = issuedBy;
        this.managerApproval = managerApproval;
    }
}