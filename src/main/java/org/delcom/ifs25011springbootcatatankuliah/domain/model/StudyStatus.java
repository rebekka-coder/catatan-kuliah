package org.delcom.ifs25011springbootcatatankuliah.domain.model;

public enum StudyStatus {
    BARU_DICATAT("Baru Dicatat"),
    PERLU_DIULANG("Perlu Diulang"),
    SIAP_DIUJI("Siap Diuji");

    private final String label;

    StudyStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static StudyStatus fromString(String value) {
        if (value == null || value.isBlank()) {
            return BARU_DICATAT;
        }
        return StudyStatus.valueOf(value.trim().toUpperCase());
    }
}
