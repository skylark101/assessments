package com.reportservice.service;

import com.reportservice.client.StudentApiClient;
import com.reportservice.dto.StudentDto;
import com.reportservice.pdf.PdfGeneratorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class StudentReportService {

    private final StudentApiClient studentApiClient;
    private final PdfGeneratorService pdfGeneratorService;

    public byte[] generateStudentReport(int id) {
        log.info("Generating report for student id={}", id);

        StudentDto student = studentApiClient.getStudentById(id);
        return pdfGeneratorService.generateStudentReport(student);
    }
}

