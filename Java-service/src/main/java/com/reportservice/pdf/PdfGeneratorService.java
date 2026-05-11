package com.reportservice.pdf;

import com.reportservice.dto.StudentDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.draw.LineSeparator;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
@Slf4j
public class PdfGeneratorService {

    public byte[] generateStudentReport(StudentDto student) {
        if (student == null) {
            throw new IllegalArgumentException("student must not be null");
        }

        log.info("Generating PDF for student id={}", student.getId());

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 50, 50, 50, 50);
            PdfWriter.getInstance(document, baos);
            document.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
            Paragraph title = new Paragraph("Student Report", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);

            // Separator line
            document.add(Chunk.NEWLINE);
            LineSeparator separator = new LineSeparator();
            separator.setLineColor(java.awt.Color.GRAY);
            Paragraph sep = new Paragraph();
            sep.add(new Chunk(separator));
            document.add(sep);
            document.add(Chunk.NEWLINE);

            PdfPTable table = new PdfPTable(2);
            table.setWidthPercentage(100);
            table.setWidths(new float[]{32f, 68f});

            addRow(table, "Student ID", format(student.getId()));
            addRow(table, "Name", format(student.getName()));
            addRow(table, "Email", format(student.getEmail()));
            addRow(table, "Class", format(student.getStudentClass()));
            addRow(table, "Section", format(student.getSection()));
            addRow(table, "Roll Number", format(student.getRoll()));
            addRow(table, "Admission Date", format(student.getAdmissionDate()));
            addRow(table, "Father Name", format(student.getFatherName()));
            addRow(table, "Guardian Phone", format(student.getGuardianPhone()));

            document.add(table);

            // Bottom timestamp
            document.add(Chunk.NEWLINE);
            String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            Paragraph generatedAt = new Paragraph("Generated at: " + ts, FontFactory.getFont(FontFactory.HELVETICA, 10));
            generatedAt.setAlignment(Element.ALIGN_CENTER);
            document.add(generatedAt);

            document.close();
            return baos.toByteArray();
        } catch (Exception e) {
            log.error("PDF generation failed", e);
            throw new ResponseStatusException(
                    org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR,
                    "PDF generation failure",
                    e
            );
        }
    }

    private void addRow(PdfPTable table, String label, String value) {
        Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11);
        Font valueFont = FontFactory.getFont(FontFactory.HELVETICA, 11);

        PdfPCell labelCell = new PdfPCell(new Phrase(label, labelFont));
        labelCell.setBackgroundColor(new java.awt.Color(245, 245, 245));
        labelCell.setPadding(6);

        PdfPCell valueCell = new PdfPCell(new Phrase(value, valueFont));
        valueCell.setPadding(6);

        table.addCell(labelCell);
        table.addCell(valueCell);
    }

    private String format(Object v) {
        if (v == null) return "N/A";
        String s = String.valueOf(v).trim();
        return s.isEmpty() ? "N/A" : s;
    }
}

