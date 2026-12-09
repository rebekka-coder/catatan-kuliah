package org.delcom.ifs25011springbootcatatankuliah.domain.model;

public enum SourceType {
    NONE("Teks"),
    PDF("PDF"),
    IMAGE("JPG"),
    YOUTUBE("YouTube");

    private final String label;

    SourceType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isFile() {
        return this == PDF || this == IMAGE;
    }

    public static SourceType fromString(String value) {
        if (value == null || value.isBlank()) {
            return NONE;
        }
        return SourceType.valueOf(value.trim().toUpperCase());
    }
}
