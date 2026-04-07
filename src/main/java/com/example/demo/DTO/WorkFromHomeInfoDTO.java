package com.example.demo.DTO;

import lombok.Data;

@Data
public class WorkFromHomeInfoDTO {
    private String verificationCode;
    private String employeeName;
    private String position;
    private String reason;
    private String managerApproval;
    private String documentType;

    public WorkFromHomeInfoDTO() {

    }

    public WorkFromHomeInfoDTO(String verificationCode, String employeeName, String position, String reason,
            String managerApproval, String documentType) {
        this.verificationCode = verificationCode;
        this.employeeName = employeeName;
        this.position = position;
        this.reason = reason;
        this.managerApproval = managerApproval;
        this.documentType = documentType;
    }
}
