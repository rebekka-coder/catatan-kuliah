package org.delcom.ifs25011springbootcatatankuliah.domain.model;

public enum NoteStatus {
    DRAFT("Draft"),
    PERLU_REVIEW("Perlu Review"),
    SELESAI_DIPELAJARI("Selesai Dipelajari"),
    PENTING("Penting"),
    ARSIP("Arsip");

    private final String label;

    NoteStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static NoteStatus fromString(String value) {
        if (value == null || value.isBlank()) {
            return DRAFT;
        }
        return NoteStatus.valueOf(value.trim().toUpperCase());
    }
}
