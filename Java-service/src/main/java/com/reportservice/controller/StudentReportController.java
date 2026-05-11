package com.reportservice.controller;

import com.reportservice.service.StudentReportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/students")
@RequiredArgsConstructor
@Slf4j
public class StudentReportController {

    private final StudentReportService studentReportService;

    @GetMapping("/{id}/report")
    public ResponseEntity<byte[]> downloadStudentReport(@PathVariable int id) {
        log.info("Received request for student PDF report id={}", id);

        byte[] pdfBytes = studentReportService.generateStudentReport(id);

        String filename = "student-report-" + id + ".pdf";
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + filename);

        return ResponseEntity
                .ok()
                .headers(headers)
                .body(pdfBytes);
    }
}

