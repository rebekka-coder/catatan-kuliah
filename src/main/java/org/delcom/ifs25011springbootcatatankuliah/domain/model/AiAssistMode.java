package org.delcom.ifs25011springbootcatatankuliah.domain.model;

public enum AiAssistMode {
    SUMMARY_TOPICS(
            "Ringkasan & Topik Bahasan",
            "Materi ini membahas apa saja, lengkap dengan poin-poin intinya.",
            "Ringkasan"),
    ANALOGY(
            "Pahamkan Pakai Analogi",
            "Konsep rumit jadi analogi sehari-hari + kesalahan umum saat ujian/praktikum.",
            "Analogi"),
    GAP_CHECK(
            "Cek Celah Materi & Latihan Singkat",
            "Temukan bagian penting yang belum tercatat + 3 pertanyaan uji pemahaman.",
            "Cek Celah");

    private final String label;
    private final String description;
    private final String shortLabel;

    AiAssistMode(String label, String description, String shortLabel) {
        this.label = label;
        this.description = description;
        this.shortLabel = shortLabel;
    }

    public String getLabel() {
        return label;
    }

    public String getDescription() {
        return description;
    }

    public String getShortLabel() {
        return shortLabel;
    }
}
