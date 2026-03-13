package io.github.rikkakawaii0612.gva;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.function.Consumer;

public class ExcelUtil {
    // Accept .xlsx files
    static void readExcel(String filePath, Consumer<Row> action, int fromRow, int toRow) {
        try (FileInputStream fis = new FileInputStream(filePath)) {
            Workbook workbook = new XSSFWorkbook(fis);
            Sheet sheet = workbook.getSheetAt(0);
            for (int i = fromRow; i <= toRow; i++) {
                action.accept(sheet.getRow(i));
            }
        } catch (IOException e) {
            System.out.println("Excel File Import Failed. Message: \n" + e.getLocalizedMessage());
        }
    }
}