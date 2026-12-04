package com.finfin.backend.service.file;

import com.finfin.backend.entity.enums.TransactionType;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Component
public class CsvExporter {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public byte[] write(List<ExportRow> rows) {
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append("Data;Carteira;Categoria;Tipo;Descrição;Valor;Criado por\r\n");
        for (ExportRow r : rows) {
            sb.append(DATE.format(r.date())).append(';')
                    .append(cell(r.wallet())).append(';')
                    .append(cell(r.category())).append(';')
                    .append(r.type() == TransactionType.RECEIPT ? "Receita" : "Despesa").append(';')
                    .append(cell(r.description())).append(';')
                    .append(r.value().toPlainString().replace('.', ',')).append(';')
                    .append(cell(r.createdBy())).append("\r\n");
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String cell(String value) {
        if (value == null) return "";
        String s = value;
        if (!s.isEmpty() && "=+-@\t\r".indexOf(s.charAt(0)) >= 0) s = "'" + s;   // formula guard
        if (s.contains(";") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
            s = "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }
}