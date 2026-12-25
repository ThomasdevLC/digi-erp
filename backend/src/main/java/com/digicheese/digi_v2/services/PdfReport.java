package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.DocumentDTO;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.librepdf.openpdf.fonts.Liberation;
import org.openpdf.text.Document;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.pdf.ColumnText;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfPageEventHelper;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.http.MediaType;

// A4 document made of a title, some lines of text and an optional table, whose header is repeated on each page
class PdfReport {

    private static final float MARGIN = 40;
    private static final float CELL_PADDING = 5;
    private static final float MIN_ROW_HEIGHT = 22;
    private static final int TITLE_SIZE = 16;
    private static final int TEXT_SIZE = 9;

    private final String title;
    private final String editionDate;
    private final List<String> texts = new ArrayList<>();
    private final List<Column> columns = new ArrayList<>();
    private final List<String[]> rows = new ArrayList<>();

    PdfReport(String title) {
        this(title, ParisTime.formatDayAndTime(Instant.now()));
    }

    PdfReport(String title, String editionDate) {
        this.title = title;
        this.editionDate = editionDate;
    }

    PdfReport addText(String text) {
        texts.add(text);
        return this;
    }

    PdfReport addColumn(String label, float width) {
        columns.add(new Column(label, width, Element.ALIGN_LEFT));
        return this;
    }

    PdfReport addNumberColumn(String label, float width) {
        columns.add(new Column(label, width, Element.ALIGN_RIGHT));
        return this;
    }

    PdfReport addRow(String... values) {
        rows.add(values);
        return this;
    }

    DocumentDTO toDocument(String name) {
        return new DocumentDTO(name + "-" + ParisTime.today() + ".pdf", MediaType.APPLICATION_PDF_VALUE, toBytes());
    }

    byte[] toBytes() {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try {
            // Embedded fonts: accents and other alphabets look the same on every computer
            Font titleFont = Liberation.SANS_BOLD.create(TITLE_SIZE);
            Font headerFont = Liberation.SANS_BOLD.create(TEXT_SIZE);
            Font textFont = Liberation.SANS.create(TEXT_SIZE);

            Document document = new Document(PageSize.A4, MARGIN, MARGIN, MARGIN, MARGIN);
            PdfWriter writer = PdfWriter.getInstance(document, output);
            writer.setPageEvent(new Footer(textFont));
            document.addTitle(title);
            document.setDocumentLanguage("fr-FR");
            document.open();
            document.add(new Paragraph(title, titleFont));
            for (String text : texts) {
                // An empty paragraph would take no room
                document.add(new Paragraph(text.isEmpty() ? " " : text, textFont));
            }
            if (!columns.isEmpty()) {
                document.add(createTable(headerFont, textFont));
            }
            document.close();
        } catch (IOException exception) {
            throw new UncheckedIOException("Police de caractères illisible", exception);
        }
        return output.toByteArray();
    }

    private PdfPTable createTable(Font headerFont, Font textFont) {
        PdfPTable table = new PdfPTable(columns.size());
        float[] widths = new float[columns.size()];
        for (int i = 0; i < widths.length; i++) {
            widths[i] = columns.get(i).width();
        }
        table.setWidths(widths);
        table.setWidthPercentage(100);
        table.setSpacingBefore(MIN_ROW_HEIGHT / 2);
        table.setHeaderRows(1);
        columns.forEach(column -> table.addCell(createCell(column.label(), headerFont, column)));
        for (String[] row : rows) {
            for (int i = 0; i < row.length; i++) {
                table.addCell(createCell(row[i], textFont, columns.get(i)));
            }
        }
        return table;
    }

    private static PdfPCell createCell(String text, Font font, Column column) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(column.alignment());
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setPadding(CELL_PADDING);
        cell.setMinimumHeight(MIN_ROW_HEIGHT);
        return cell;
    }

    private record Column(String label, float width, int alignment) {}

    private final class Footer extends PdfPageEventHelper {

        private final Font font;

        private Footer(Font font) {
            this.font = font;
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            float y = document.bottom() - MARGIN / 2;
            write(writer, Element.ALIGN_LEFT, title + ", édité le " + editionDate, document.left(), y);
            write(writer, Element.ALIGN_RIGHT, "Page " + writer.getPageNumber(), document.right(), y);
        }

        private void write(PdfWriter writer, int alignment, String text, float x, float y) {
            ColumnText.showTextAligned(writer.getDirectContent(), alignment, new Phrase(text, font), x, y, 0);
        }
    }
}
