package org.delcom.ifs25011springbootcatatankuliah.domain.model;

public enum AiAssistMode {
    SUMMARY_KEY_POINTS("Ringkasan & Poin Inti"),
    EVERYDAY_ANALOGY("Jelaskan Pakai Analogi Sehari-hari"),
    GAP_DETECTOR("Cek Bagian yang Kurang (Gap Detector)");

    private final String label;

    AiAssistMode(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
