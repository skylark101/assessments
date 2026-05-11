package com.reportservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class StudentDto {
    private Integer id;
    private String name;
    private String email;

    // Backend JSON uses "class" (reserved word in Java).
    @JsonProperty("class")
    private String studentClass;

    private String section;
    private Integer roll;
    private String admissionDate;
    private String fatherName;
    private String guardianPhone;
}

