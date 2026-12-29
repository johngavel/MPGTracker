/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.mpgtracker.core.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Pure-Java RFC 4180 CSV encoder and parser supporting quoted commas, quotes, and newlines. */
public final class CsvCodec {

  private CsvCodec() {}

  static Map<String, Integer> mapHeaders(List<String> headerRow) {
    Map<String, Integer> map = new HashMap<>();
    for (int i = 0; i < headerRow.size(); i++) {
      map.put(headerRow.get(i).trim().toLowerCase(Locale.ROOT), i);
    }
    return map;
  }

  static String cell(List<String> row, Map<String, Integer> headerIndex, String name) {
    Integer idx = headerIndex.get(name);
    if (idx == null || idx >= row.size()) {
      return "";
    }
    return row.get(idx).trim();
  }

  /**
   * Formats a row of fields as a single RFC 4180 CSV line (without trailing newline).
   *
   * @param fields field values in column order
   * @return encoded CSV line
   */
  public static String formatRow(List<String> fields) {
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < fields.size(); i++) {
      if (i > 0) {
        sb.append(',');
      }
      sb.append(escapeField(fields.get(i)));
    }
    return sb.toString();
  }

  /**
   * Escapes a single CSV field according to RFC 4180.
   *
   * @param raw raw field text (may be null)
   * @return escaped CSV field
   */
  public static String escapeField(String raw) {
    if (raw == null || raw.isEmpty()) {
      return "";
    }
    boolean needsQuotes =
        raw.indexOf(',') >= 0
            || raw.indexOf('"') >= 0
            || raw.indexOf('\n') >= 0
            || raw.indexOf('\r') >= 0;
    return needsQuotes ? "\"" + raw.replace("\"", "\"\"") + "\"" : raw;
  }

  /**
   * Parses UTF-8 CSV content into a list of rows, skipping empty trailing lines.
   *
   * @param content raw CSV text
   * @return parsed rows (each row is a list of field values)
   */
  public static List<List<String>> parse(String content) {
    if (content == null || content.isEmpty()) {
      return List.of();
    }
    return new Parser(stripBom(content)).run();
  }

  private static String stripBom(String content) {
    return !content.isEmpty() && content.charAt(0) == '\uFEFF' ? content.substring(1) : content;
  }

  private static final class Parser {
    private final String text;
    private final List<List<String>> rows = new ArrayList<>();
    private final List<String> currentRow = new ArrayList<>();
    private final StringBuilder field = new StringBuilder();
    private boolean inQuotes;
    private int pos;

    Parser(String text) {
      this.text = text;
    }

    List<List<String>> run() {
      while (pos < text.length()) {
        if (inQuotes) {
          stepQuoted();
        } else {
          stepUnquoted();
        }
        pos++;
      }
      if (inQuotes) {
        throw new IllegalArgumentException("Unterminated quoted field in CSV");
      }
      if (!field.isEmpty() || !currentRow.isEmpty()) {
        commitRow();
      }
      return rows;
    }

    private void stepQuoted() {
      char ch = text.charAt(pos);
      if (ch != '"') {
        field.append(ch);
        return;
      }
      if (pos + 1 < text.length() && text.charAt(pos + 1) == '"') {
        field.append('"');
        pos++;
      } else {
        inQuotes = false;
      }
    }

    private void stepUnquoted() {
      char ch = text.charAt(pos);
      if (ch == '"' && field.isEmpty()) {
        inQuotes = true;
      } else if (ch == ',') {
        currentRow.add(field.toString());
        field.setLength(0);
      } else if (ch == '\r' || ch == '\n') {
        commitRow();
        if (ch == '\r' && pos + 1 < text.length() && text.charAt(pos + 1) == '\n') {
          pos++;
        }
      } else {
        field.append(ch);
      }
    }

    private void commitRow() {
      currentRow.add(field.toString());
      field.setLength(0);
      if (!isBlankRow(currentRow)) {
        rows.add(List.copyOf(currentRow));
      }
      currentRow.clear();
    }

    private static boolean isBlankRow(List<String> row) {
      for (String cell : row) {
        if (!cell.isBlank()) {
          return false;
        }
      }
      return true;
    }
  }
}
