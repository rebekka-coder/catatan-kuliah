package org.delcom.ifs25011springbootcatatankuliah.adapter.storage;

import org.delcom.ifs25011springbootcatatankuliah.domain.exception.DomainException;
import org.delcom.ifs25011springbootcatatankuliah.support.TestPdfs;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class LocalFileStorageTest {

    @TempDir
    Path tempDir;

    private LocalFileStorage storage;

    @BeforeEach
    void setUp() {
        storage = new LocalFileStorage(tempDir);
    }

    @Test
    void savesReadsAndDeletesNoteMaterials() throws Exception {
        String pdfPath = storage.saveFile("notes", "slide.pdf", "application/pdf", TestPdfs.simplePdf("Halo"));
        String pngPath = storage.saveFile("notes", "papan.png", "image/png", TestPdfs.fakePng());
        String jpgPath = storage.saveFile("notes", "foto.jpeg", "image/jpeg", TestPdfs.fakeJpg());

        assertTrue(pdfPath.startsWith("/uploads/notes/") && pdfPath.endsWith(".pdf"));
        assertTrue(pngPath.endsWith(".png"));
        assertTrue(jpgPath.endsWith(".jpg"));
        assertTrue(storage.readFile(pdfPath).length > 0);

        storage.deleteFile(pdfPath);
        assertFalse(Files.exists(tempDir.resolve(pdfPath.substring("/uploads/".length()))));
        assertThrows(DomainException.class, () -> storage.readFile(pdfPath));
    }

    @Test
    void usesFilenameWhenBrowserSendsGenericMimeType() {
        String path = storage.saveFile("notes", "scan.JPG", "application/octet-stream", TestPdfs.fakeJpg());
        assertTrue(path.endsWith(".jpg"));
    }

    @Test
    void notesRejectUnsupportedFormatsAndSpoofedContent() {
        assertThrows(DomainException.class, () ->
                storage.saveFile("notes", "anim.gif", "image/gif", new byte[]{'G', 'I', 'F', '8', '9', 'a', 0, 0}));
        assertThrows(DomainException.class, () ->
                storage.saveFile("notes", "doc.docx", "application/vnd.openxmlformats", new byte[]{1, 2, 3}));
        assertThrows(DomainException.class, () ->
                storage.saveFile("notes", "palsu.png", "image/png", new byte[]{1, 2, 3, 4, 5, 6, 7, 8, 9, 10}));
        assertThrows(DomainException.class, () ->
                storage.saveFile("notes", "palsu.pdf", "application/pdf", "bukan pdf".getBytes()));
        assertThrows(DomainException.class, () -> storage.saveFile("notes", "kosong.pdf", "application/pdf", new byte[0]));
    }

    @Test
    void avatarsStillAcceptGifAndWebpButNotPdf() {
        String gif = storage.saveFile("avatars", "a.gif", "image/gif", new byte[]{'G', 'I', 'F', '8', '9', 'a', 0, 0});
        assertTrue(gif.startsWith("/uploads/avatars/") && gif.endsWith(".gif"));
        assertThrows(DomainException.class, () ->
                storage.saveFile("avatars", "a.pdf", "application/pdf", TestPdfs.simplePdf("x")));
    }

    @Test
    void rejectsPathTraversalAndUnknownSubfolders() {
        assertThrows(DomainException.class, () -> storage.readFile("/uploads/../secret.txt"));
        assertThrows(DomainException.class, () -> storage.readFile("/etc/passwd"));
        assertThrows(DomainException.class, () ->
                storage.saveFile("other", "a.png", "image/png", TestPdfs.fakePng()));
    }
}
