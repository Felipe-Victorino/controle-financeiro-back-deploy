package com.finfin.backend.service.file;

import com.finfin.backend.entity.enums.TransactionType;
import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;

import java.awt.*;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Component
public class PdfExporter {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final NumberFormat MONEY = NumberFormat.getCurrencyInstance(Locale.of("pt", "BR"));

    public byte[] write(ExportData data) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (Document doc = new Document(PageSize.A4.rotate(), 36, 36, 36, 36)) {
            PdfWriter.getInstance(doc, out);
            doc.open();

            doc.add(new Paragraph("Relatório de transações",
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16)));
            doc.add(new Paragraph(data.scope() + "   |   Gerado em " + DATE.format(LocalDate.now()),
                    FontFactory.getFont(FontFactory.HELVETICA, 9)));
            doc.add(Chunk.NEWLINE);

            PdfPTable table = new PdfPTable(new float[]{11, 18, 18, 10, 29, 14});
            table.setWidthPercentage(100);
            table.setHeaderRows(1);   // repeats the header on every page
            Font head = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9);
            for (String h : List.of("Data", "Carteira", "Categoria", "Tipo", "Descrição", "Valor")) {
                PdfPCell c = new PdfPCell(new Phrase(h, head));
                c.setBackgroundColor(new Color(230, 230, 230));
                table.addCell(c);
            }

            Font body = FontFactory.getFont(FontFactory.HELVETICA, 9);
            BigDecimal receipts = BigDecimal.ZERO, expenses = BigDecimal.ZERO;
            for (ExportRow r : data.rows()) {
                boolean receipt = r.type() == TransactionType.RECEIPT;
                if (receipt) receipts = receipts.add(r.value());
                else expenses = expenses.add(r.value());
                table.addCell(new Phrase(DATE.format(r.date()), body));
                table.addCell(new Phrase(r.wallet(), body));
                table.addCell(new Phrase(r.category(), body));
                table.addCell(new Phrase(receipt ? "Receita" : "Despesa", body));
                table.addCell(new Phrase(r.description() == null ? "" : r.description(), body));
                PdfPCell value = new PdfPCell(new Phrase(MONEY.format(r.value()), body));
                value.setHorizontalAlignment(Element.ALIGN_RIGHT);
                table.addCell(value);
            }
            doc.add(table);

            Font bold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);
            doc.add(Chunk.NEWLINE);
            doc.add(new Paragraph("Receitas: " + MONEY.format(receipts)
                    + "     Despesas: " + MONEY.format(expenses)
                    + "     Saldo: " + MONEY.format(receipts.subtract(expenses)), bold));
        } catch (Exception e) {
            throw new IllegalStateException("Falha ao gerar o PDF", e);
        }
        return out.toByteArray();
    }
}
