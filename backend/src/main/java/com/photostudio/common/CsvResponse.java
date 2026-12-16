package com.photostudio.common;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.nio.charset.StandardCharsets;

/** CSV 导出：带 UTF-8 BOM，Excel 双击可直接打开 */
public final class CsvResponse {

    private CsvResponse() {
    }

    public static ResponseEntity<byte[]> of(String filename, String csv) {
        byte[] body = ("\uFEFF" + csv).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .contentLength(body.length)
                .body(body);
    }
}
