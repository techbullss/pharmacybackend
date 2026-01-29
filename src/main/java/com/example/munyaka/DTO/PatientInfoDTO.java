package com.example.munyaka.DTO;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PatientInfoDTO {
    private String age;
    private String condition;
    private String prescriptionNumber;
    private String doctorName;
    private String insuranceProvider;
}