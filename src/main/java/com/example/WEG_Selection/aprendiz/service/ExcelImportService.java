package com.example.WEG_Selection.aprendiz.service;

import com.example.WEG_Selection.aprendiz.dto.AprendizImportDTO;
import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;

@Service
public class ExcelImportService {

    public List<AprendizImportDTO> importarPlanilha(MultipartFile file) throws Exception {
        List<AprendizImportDTO> aprendizes = new ArrayList<>();
        DataFormatter formatter = new DataFormatter();

        try (InputStream inputStream = file.getInputStream();
             Workbook workbook = WorkbookFactory.create(inputStream)) {

            Sheet sheet = workbook.getSheetAt(0);

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null || isRowEmpty(row)) continue;

                String matricula = getCellValueAsString(row.getCell(0), formatter);
                String nomeCompleto = getCellValueAsString(row.getCell(1), formatter);
                String cpf = getCellValueAsString(row.getCell(2), formatter);
                LocalDate dataNascimento = getCellAsLocalDate(row.getCell(3));
                String email = getCellValueAsString(row.getCell(4), formatter);
                String telefone = getCellValueAsString(row.getCell(5), formatter);
                String endereco = getCellValueAsString(row.getCell(6), formatter);
                String codigoTurma = getCellValueAsString(row.getCell(7), formatter);
                String moduloAtual = getCellValueAsString(row.getCell(8), formatter);

                BigDecimal mediaGlobal = getCellAsBigDecimal(row.getCell(9));
                BigDecimal frequenciaDecimal = getCellAsBigDecimal(row.getCell(10));
                BigDecimal frequencia = frequenciaDecimal != null
                        ? frequenciaDecimal.multiply(BigDecimal.valueOf(100))
                        : null;

                String status = getCellValueAsString(row.getCell(11), formatter);
                LocalDate dataInicioCurso = getCellAsLocalDate(row.getCell(12));
                LocalDate dataFimCurso = getCellAsLocalDate(row.getCell(13));
                List<String> areaInteresse = parseAreaInteresse(getCellValueAsString(row.getCell(14), formatter));

                aprendizes.add(new AprendizImportDTO(
                        matricula, nomeCompleto, cpf, dataNascimento,
                        email, telefone, endereco, codigoTurma, moduloAtual,
                        mediaGlobal, frequencia, status, dataInicioCurso,
                        dataFimCurso, areaInteresse
                ));
            }
        }
        return aprendizes;
    }

    private String getCellValueAsString(Cell cell, DataFormatter formatter) {
        if (cell == null) return null;
        String value = formatter.formatCellValue(cell).trim();
        return value.isEmpty() ? null : value;
    }

    private BigDecimal getCellAsBigDecimal(Cell cell) {
        if (cell == null || cell.getCellType() == CellType.BLANK) return null;

        if (cell.getCellType() == CellType.NUMERIC) {
            return BigDecimal.valueOf(cell.getNumericCellValue());
        }
        if (cell.getCellType() == CellType.STRING) {
            try {
                String value = cell.getStringCellValue().trim().replace(",", ".");
                return new BigDecimal(value);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        if (cell.getCellType() == CellType.FORMULA) {
            try {
                return BigDecimal.valueOf(cell.getNumericCellValue());
            } catch (Exception e) {
                return null;
            }
        }
        return null;
    }

    private LocalDate getCellAsLocalDate(Cell cell) {
        if (cell == null) return null;
        if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            return cell.getDateCellValue().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        }
        return null;
    }

    private List<String> parseAreaInteresse(String rawText) {
        if (rawText == null || rawText.isBlank()) return Collections.emptyList();
        return Arrays.stream(rawText.split("[,;]"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    private boolean isRowEmpty(Row row) {
        if (row == null || row.getFirstCellNum() < 0) return true;
        for (int c = row.getFirstCellNum(); c < row.getLastCellNum(); c++) {
            Cell cell = row.getCell(c);
            if (cell != null && cell.getCellType() != CellType.BLANK) return false;
        }
        return true;
    }
}