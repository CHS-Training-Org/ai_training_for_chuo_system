package com.example.bookflow.application;

/**
 * ダウンロード用の CSV ファイル。
 *
 * @param fileName ファイル名（{@code Content-Disposition} に使う）
 * @param content 本文（UTF-8 の BOM 付き）
 */
public record CsvFile(String fileName, byte[] content) {}
