package com.finfin.backend.service.file;

import java.util.List;

public record ExportData(String scope, List<ExportRow> rows) {
}
