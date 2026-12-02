package com.example.WEG_Selection.aprendiz.service;

import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.aprendiz.model.NotaMateria;
import com.example.WEG_Selection.aprendiz.model.enums.Materia;
import com.example.WEG_Selection.aprendiz.model.enums.StatusAprendiz;
import com.example.WEG_Selection.turma.model.enums.Status;
import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.math.BigDecimal;
import java.util.*;

/**
 * Lê planilhas Excel de aprendizes, identificando as colunas de matérias pelo
 * cabeçalho e montando as entidades {@link Aprendiz} com suas notas.
 *
 * <p>Atende RF21 (specs/007-historico-e-carga-de-dados) e apoia RF07-A6
 * (specs/001-aprendizes-e-turmas).</p>
 */
@Service
public class ExcelImportService {

    /**
     * Lê a primeira aba da planilha e monta a lista de aprendizes. As colunas 0 e 1
     * são matrícula e nome; a partir da coluna 3, os cabeçalhos são associados às
     * matérias conhecidas.
     *
     * @param inputStream conteúdo da planilha
     * @return aprendizes lidos, com status {@code ATIVO} e notas preenchidas
     * @throws Exception se não for possível abrir a planilha
     */
    public List<Aprendiz> importarPlanilha(InputStream inputStream) throws Exception {
        List<Aprendiz> aprendizes = new ArrayList<>();
        DataFormatter formatter = new DataFormatter();

        try (Workbook workbook = WorkbookFactory.create(inputStream)) {

            Sheet sheet = workbook.getSheetAt(0);
            Row headerRow = sheet.getRow(0);
            if (headerRow == null) return aprendizes;

            Map<Integer, Materia> mapaMateriaColuna = new HashMap<>();
            for (int c = 3; c < headerRow.getLastCellNum(); c++) {
                Cell cell = headerRow.getCell(c);
                if (cell != null) {
                    String headerText = formatter.formatCellValue(cell);
                    Materia materia = Materia.deCabecalho(headerText);
                    if (materia != null) {
                        mapaMateriaColuna.put(c, materia);
                    }
                }
            }

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null || isRowEmpty(row)) continue;

                String matricula = getCellValueAsString(row.getCell(0), formatter);
                String nomeCompleto = getCellValueAsString(row.getCell(1), formatter);

                List<NotaMateria> notas = new ArrayList<>();
                for (Map.Entry<Integer, Materia> entry : mapaMateriaColuna.entrySet()) {
                    BigDecimal nota = getCellAsBigDecimal(row.getCell(entry.getKey()));
                    if (nota != null) {
                        notas.add(NotaMateria.builder()
                                .materia(entry.getValue())
                                .nota(nota)
                                .build());
                    }
                }

                aprendizes.add(Aprendiz.builder()
                        .matricula(matricula)
                        .nomeCompleto(nomeCompleto)
                        .status(StatusAprendiz.ATIVO)
                        .notas(notas)
                        .build());
            }
        }
        return aprendizes;
    }

    /**
     * Lê a planilha recebida como upload e delega a leitura para o fluxo baseado em
     * {@link InputStream}.
     *
     * @param file arquivo da planilha
     * @return aprendizes lidos, com status {@code ATIVO} e notas preenchidas
     * @throws Exception se não for possível abrir a planilha
     */
    public List<Aprendiz> importarPlanilha(MultipartFile file) throws Exception {
        try (InputStream is = file.getInputStream()) {
            return importarPlanilha(is);
        }
    }

    private String getCellValueAsString(Cell cell, DataFormatter formatter) {
        if (cell == null) return null;
        String val = formatter.formatCellValue(cell).trim();
        return val.isEmpty() ? null : val;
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

    private boolean isRowEmpty(Row row) {
        if (row == null || row.getFirstCellNum() < 0) return true;
        for (int c = row.getFirstCellNum(); c < row.getLastCellNum(); c++) {
            Cell cell = row.getCell(c);
            if (cell != null && cell.getCellType() != CellType.BLANK) return false;
        }
        return true;
    }
}