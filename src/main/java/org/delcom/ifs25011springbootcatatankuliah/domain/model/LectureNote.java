package org.delcom.ifs25011springbootcatatankuliah.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

public class LectureNote {

    private Long id;
    private Long userId;
    private String title;
    private String courseName;
    private String sessionLabel;
    private StudyStatus studyStatus;
    private String content;
    private SourceType sourceType;
    private String sourcePathOrUrl;
    private String extractedContent;
    private Instant createdAt;
    private Instant updatedAt;

    public LectureNote() {
        this.studyStatus = StudyStatus.BARU_DICATAT;
        this.sourceType = SourceType.NONE;
        this.content = "";
    }

    @SuppressWarnings("java:S107") // Konstruktor penuh sengaja memetakan satu baris tabel lecture_notes.
    public LectureNote(
            Long id,
            Long userId,
            String title,
            String courseName,
            String sessionLabel,
            StudyStatus studyStatus,
            String content,
            SourceType sourceType,
            String sourcePathOrUrl,
            String extractedContent,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = id;
        this.userId = userId;
        this.title = title;
        this.courseName = courseName;
        this.sessionLabel = sessionLabel;
        this.studyStatus = studyStatus != null ? studyStatus : StudyStatus.BARU_DICATAT;
        this.content = content != null ? content : "";
        this.sourceType = sourceType != null ? sourceType : SourceType.NONE;
        this.sourcePathOrUrl = sourcePathOrUrl;
        this.extractedContent = extractedContent;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCourseName() {
        return courseName;
    }

    public void setCourseName(String courseName) {
        this.courseName = courseName;
    }

    public String getSessionLabel() {
        return sessionLabel;
    }

    public void setSessionLabel(String sessionLabel) {
        this.sessionLabel = sessionLabel;
    }

    public StudyStatus getStudyStatus() {
        return studyStatus;
    }

    public void setStudyStatus(StudyStatus studyStatus) {
        this.studyStatus = studyStatus != null ? studyStatus : StudyStatus.BARU_DICATAT;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content != null ? content : "";
    }

    public SourceType getSourceType() {
        return sourceType;
    }

    public void setSourceType(SourceType sourceType) {
        this.sourceType = sourceType != null ? sourceType : SourceType.NONE;
    }

    public String getSourcePathOrUrl() {
        return sourcePathOrUrl;
    }

    public void setSourcePathOrUrl(String sourcePathOrUrl) {
        this.sourcePathOrUrl = sourcePathOrUrl;
    }

    public String getExtractedContent() {
        return extractedContent;
    }

    public void setExtractedContent(String extractedContent) {
        this.extractedContent = extractedContent;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public boolean isPdf() {
        return sourceType == SourceType.PDF;
    }

    public boolean isImage() {
        return sourceType == SourceType.IMAGE;
    }

    public boolean isYoutube() {
        return sourceType == SourceType.YOUTUBE;
    }

    public boolean hasExtractedContent() {
        return extractedContent != null && !extractedContent.isBlank();
    }

    public Optional<String> youtubeVideoId() {
        return isYoutube() ? YoutubeLinks.extractVideoId(sourcePathOrUrl) : Optional.empty();
    }

    /**
     * Label badge jenis sumber: Teks, PDF, JPG, PNG, atau YouTube.
     */
    public String sourceBadgeLabel() {
        if (sourceType == SourceType.IMAGE && sourcePathOrUrl != null
                && sourcePathOrUrl.toLowerCase().endsWith(".png")) {
            return "PNG";
        }
        return sourceType.getLabel();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof LectureNote other)) return false;
        return Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
