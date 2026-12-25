package com.digicheese.digi_v2.services;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.parser.PdfTextExtractor;

class ReportFilesTest {

    @Test
    void repeatsTheHeaderAndNumbersEveryPage() throws IOException {
        PdfReport report = new PdfReport("État", "25/12/2026 à 10:00")
                .addText("Créé à Besançon")
                .addColumn("Désignation", 3)
                .addNumberColumn("Quantité", 1);
        for (int i = 1; i <= 100; i++) {
            report.addRow("Pâté n° " + i, String.valueOf(1000 + i));
        }

        PdfReader reader = new PdfReader(report.toBytes());

        assertThat(reader.getNumberOfPages()).isGreaterThan(2);
        StringBuilder text = new StringBuilder();
        for (int page = 1; page <= reader.getNumberOfPages(); page++) {
            String pageText = new PdfTextExtractor(reader).getTextFromPage(page);
            assertThat(pageText)
                    .contains("Désignation", "Quantité", "Page " + page, "État, édité le 25/12/2026 à 10:00");
            text.append(pageText);
        }
        assertThat(text).contains("Créé à Besançon");
        for (int i = 1; i <= 100; i++) {
            assertThat(text).contains("Pâté n° " + i, String.valueOf(1000 + i));
        }
        reader.close();
    }

    @Test
    void keepsLettersOutsideTheFrenchAlphabet() throws IOException {
        byte[] content =
                new PdfReport("Œufs", "").addColumn("Łódź €", 1).addRow("Ελιά").toBytes();

        PdfReader reader = new PdfReader(content);
        assertThat(new PdfTextExtractor(reader).getTextFromPage(1)).contains("Œufs", "Łódź €", "Ελιά");
        reader.close();
    }

    @Test
    void writesACsvReadableByAFrenchSpreadsheet() {
        byte[] content = new CsvReport()
                .addRow("Tasse à fromage", "12,90")
                .addRow("Set 6\"; raclette", "")
                .toBytes();

        assertThat(content).startsWith(0xEF, 0xBB, 0xBF);
        assertThat(new String(content, StandardCharsets.UTF_8))
                .isEqualTo("\uFEFFTasse à fromage;12,90\r\n\"Set 6\"\"; raclette\";\r\n");
    }

    @Test
    void neutralisesFormulas() {
        String content = new String(
                new CsvReport()
                        .addRow("=1+1", "+1", "-1", "@SUM(A1)", "\t=1", "=A;\"B\"", "1=1")
                        .toBytes(),
                StandardCharsets.UTF_8);

        assertThat(content).isEqualTo("\uFEFF'=1+1;'+1;'-1;'@SUM(A1);'\t=1;\"'=A;\"\"B\"\"\";1=1\r\n");
    }
}
