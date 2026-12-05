package org.delcom.ifs25011springbootcatatankuliah.domain.model;

import java.time.Instant;
import java.util.Objects;

public class LectureNote {

    private Long id;
    private Long userId;
    private String title;
    private String courseName;
    private int meetingNumber;
    private String lectureDate;
    private String content;
    private String attachmentPath;
    private NoteStatus status;
    private String aiSummary;
    private Instant createdAt;
    private Instant updatedAt;

    public LectureNote() {
        this.meetingNumber = 1;
        this.status = NoteStatus.DRAFT;
    }

    public LectureNote(
            Long id,
            Long userId,
            String title,
            String courseName,
            int meetingNumber,
            String lectureDate,
            String content,
            String attachmentPath,
            NoteStatus status,
            String aiSummary,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = id;
        this.userId = userId;
        this.title = title;
        this.courseName = courseName;
        this.meetingNumber = meetingNumber > 0 ? meetingNumber : 1;
        this.lectureDate = lectureDate;
        this.content = content;
        this.attachmentPath = attachmentPath;
        this.status = status != null ? status : NoteStatus.DRAFT;
        this.aiSummary = aiSummary;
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

    public int getMeetingNumber() {
        return meetingNumber;
    }

    public void setMeetingNumber(int meetingNumber) {
        this.meetingNumber = meetingNumber > 0 ? meetingNumber : 1;
    }

    public String getLectureDate() {
        return lectureDate;
    }

    public void setLectureDate(String lectureDate) {
        this.lectureDate = lectureDate;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getAttachmentPath() {
        return attachmentPath;
    }

    public void setAttachmentPath(String attachmentPath) {
        this.attachmentPath = attachmentPath;
    }

    public NoteStatus getStatus() {
        return status;
    }

    public void setStatus(NoteStatus status) {
        this.status = status != null ? status : NoteStatus.DRAFT;
    }

    public String getAiSummary() {
        return aiSummary;
    }

    public void setAiSummary(String aiSummary) {
        this.aiSummary = aiSummary;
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

    public boolean hasImageAttachment() {
        if (attachmentPath == null) return false;
        String lower = attachmentPath.toLowerCase();
        return lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg")
                || lower.endsWith(".webp") || lower.endsWith(".gif");
    }

    public boolean hasPdfAttachment() {
        return attachmentPath != null && attachmentPath.toLowerCase().endsWith(".pdf");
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
