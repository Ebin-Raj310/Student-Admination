package com.student.AdmissionForm.service;

import com.student.AdmissionForm.entity.Student;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

@Service
public class ExcelService {
    public byte[] exportStudents(List<Student> students) throws IOException {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Student Admissions");
            String[] headers = {"ID", "Student Name", "Email", "Phone", "Date of Birth", "Gender",
                    "Address", "Qualification", "Course", "Admission Date"};

            CellStyle headerStyle = workbook.createCellStyle();
            Font font = workbook.createFont();
            font.setBold(true);
            headerStyle.setFont(font);
            headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            CellStyle dateStyle = workbook.createCellStyle();
            dateStyle.setDataFormat(workbook.getCreationHelper().createDataFormat().getFormat("dd-mm-yyyy"));

            Row header = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowNum = 1;
            for (Student s : students) {
                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(s.getId() == null ? 0 : s.getId());
                row.createCell(1).setCellValue(safe(s.getStudentName()));
                row.createCell(2).setCellValue(safe(s.getEmail()));
                row.createCell(3).setCellValue(safe(s.getPhone())); // text keeps leading zeros
                dateCell(row, 4, s.getDob(), dateStyle);
                row.createCell(5).setCellValue(safe(s.getGender()));
                row.createCell(6).setCellValue(safe(s.getAddress()));
                row.createCell(7).setCellValue(safe(s.getQualification()));
                row.createCell(8).setCellValue(safe(s.getCourse()));
                dateCell(row, 9, s.getAdmissionDate(), dateStyle);
            }
            sheet.createFreezePane(0, 1);
            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
                if (sheet.getColumnWidth(i) > 60 * 256) sheet.setColumnWidth(i, 60 * 256);
            }
            workbook.write(output);
            return output.toByteArray();
        }
    }

    private void dateCell(Row row, int col, LocalDate date, CellStyle style) {
        Cell cell = row.createCell(col);
        if (date != null) { cell.setCellValue(date); cell.setCellStyle(style); }
        else cell.setCellValue("");
    }

    private String safe(String value) { return value == null ? "" : value; }
}
