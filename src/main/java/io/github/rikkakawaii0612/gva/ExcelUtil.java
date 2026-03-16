package io.github.rikkakawaii0612.gva;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.function.Consumer;

/**
 * 读取Excel表格的工具类。
 */
public class ExcelUtil {
    /**
     * 按需求读取表格的连续若干列。接受.xlsx文件。
     *
     * @param filePath 文件路径
     * @param action 读取操作
     * @param fromRow 开始的列（包含），第一列记为0
     * @param toRow 结束的列（包含）
     * @throws IOException 若找不到对应文件，则抛出此异常，程序终止
     */
    static void readExcel(String filePath, Consumer<Row> action, int fromRow, int toRow) throws IOException {
        try (FileInputStream fis = new FileInputStream(filePath)) {
            Workbook workbook = new XSSFWorkbook(fis);
            Sheet sheet = workbook.getSheetAt(0);
            for (int i = fromRow; i <= toRow; i++) {
                action.accept(sheet.getRow(i));
            }
        }
    }
}