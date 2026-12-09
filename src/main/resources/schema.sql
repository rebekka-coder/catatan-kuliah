-- Skema Catatan Kuliah. Aman dijalankan berulang kali (idempoten) pada PostgreSQL maupun H2 (mode PostgreSQL).

CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY,
    uid VARCHAR(64) NOT NULL UNIQUE,
    username VARCHAR(100) NOT NULL UNIQUE,
    email VARCHAR(255) NOT NULL UNIQUE,
    full_name VARCHAR(255) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL DEFAULT 'USER',
    avatar_path VARCHAR(512),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS lecture_notes (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title VARCHAR(255) NOT NULL,
    course_name VARCHAR(255) NOT NULL,
    session_label VARCHAR(100),
    study_status VARCHAR(40) NOT NULL DEFAULT 'BARU_DICATAT',
    content TEXT NOT NULL,
    source_type VARCHAR(20) NOT NULL DEFAULT 'NONE',
    source_path_or_url VARCHAR(1024),
    extracted_content TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ---------------------------------------------------------------------------
-- Migrasi dari struktur lama (meeting_number, lecture_date, attachment_path, status, ai_summary).
-- Pada database baru, kolom lama hanya ditambahkan sebentar lalu dibuang lagi sehingga tidak ada efek.
-- ---------------------------------------------------------------------------
ALTER TABLE lecture_notes ADD COLUMN IF NOT EXISTS session_label VARCHAR(100);
ALTER TABLE lecture_notes ADD COLUMN IF NOT EXISTS study_status VARCHAR(40);
ALTER TABLE lecture_notes ADD COLUMN IF NOT EXISTS source_type VARCHAR(20);
ALTER TABLE lecture_notes ADD COLUMN IF NOT EXISTS source_path_or_url VARCHAR(1024);
ALTER TABLE lecture_notes ADD COLUMN IF NOT EXISTS extracted_content TEXT;

ALTER TABLE lecture_notes ADD COLUMN IF NOT EXISTS meeting_number INTEGER;
ALTER TABLE lecture_notes ADD COLUMN IF NOT EXISTS lecture_date VARCHAR(32);
ALTER TABLE lecture_notes ADD COLUMN IF NOT EXISTS attachment_path VARCHAR(512);
ALTER TABLE lecture_notes ADD COLUMN IF NOT EXISTS status VARCHAR(40);
ALTER TABLE lecture_notes ADD COLUMN IF NOT EXISTS ai_summary TEXT;

UPDATE lecture_notes
SET session_label = CASE WHEN meeting_number IS NOT NULL THEN 'Pertemuan ' || CAST(meeting_number AS VARCHAR(10)) ELSE NULL END,
    study_status = CASE status
        WHEN 'PERLU_REVIEW' THEN 'PERLU_DIULANG'
        WHEN 'PENTING' THEN 'PERLU_DIULANG'
        WHEN 'SELESAI_DIPELAJARI' THEN 'SIAP_DIUJI'
        WHEN 'ARSIP' THEN 'SIAP_DIUJI'
        ELSE 'BARU_DICATAT' END,
    source_type = CASE
        WHEN attachment_path IS NULL THEN 'NONE'
        WHEN LOWER(attachment_path) LIKE '%.pdf' THEN 'PDF'
        ELSE 'IMAGE' END,
    source_path_or_url = attachment_path,
    content = CASE
        WHEN ai_summary IS NULL OR ai_summary = '' THEN content
        ELSE content || CHR(10) || CHR(10) || '## Ringkasan AI (lama)' || CHR(10) || ai_summary END
WHERE source_type IS NULL;

ALTER TABLE lecture_notes ALTER COLUMN study_status SET NOT NULL;
ALTER TABLE lecture_notes ALTER COLUMN source_type SET NOT NULL;

ALTER TABLE lecture_notes DROP COLUMN IF EXISTS meeting_number;
ALTER TABLE lecture_notes DROP COLUMN IF EXISTS lecture_date;
ALTER TABLE lecture_notes DROP COLUMN IF EXISTS attachment_path;
ALTER TABLE lecture_notes DROP COLUMN IF EXISTS status;
ALTER TABLE lecture_notes DROP COLUMN IF EXISTS ai_summary;

CREATE INDEX IF NOT EXISTS idx_lecture_notes_user_created ON lecture_notes (user_id, created_at DESC);
