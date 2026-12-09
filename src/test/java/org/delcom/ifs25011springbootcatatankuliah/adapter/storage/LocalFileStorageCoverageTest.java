package org.delcom.ifs25011springbootcatatankuliah.adapter.storage;

import org.delcom.ifs25011springbootcatatankuliah.domain.exception.DomainException;
import org.delcom.ifs25011springbootcatatankuliah.support.TestPdfs;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class LocalFileStorageCoverageTest {

    @TempDir
    Path tempDir;

    @Test
    void validatesFilePresenceExtensionsMimeFallbackAndEverySignature() {
        LocalFileStorage storage = new LocalFileStorage(tempDir);
        assertThrows(DomainException.class, () -> storage.saveFile("notes", "x.pdf", "application/pdf", null));
        assertThrows(DomainException.class, () -> storage.saveFile("notes", "x.pdf", "application/pdf", new byte[0]));
        assertThrows(DomainException.class, () -> storage.saveFile("notes", "x", "application/pdf", "PDF".getBytes()));
        assertThrows(DomainException.class,
                () -> storage.saveFile("avatars", "x.png", "image/png", new byte[8]));
        assertThrows(DomainException.class,
                () -> storage.saveFile("avatars", "x.jpg", "image/jpeg", new byte[]{(byte) 0xff, (byte) 0xd8, (byte) 0xff}));
        assertThrows(DomainException.class,
                () -> storage.saveFile("avatars", "x.gif", "image/gif", new byte[]{'G', 'I', 'F', '8', '9', 'a'}));
        assertThrows(DomainException.class,
                () -> storage.saveFile("avatars", "x.webp", "image/webp",
                        new byte[]{'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P'}));
        assertThrows(DomainException.class, () -> storage.saveFile("avatars", "no-extension", null,
                TestPdfs.fakePng()));

        assertTrue(storage.saveFile("avatars", "avatar.png", null, TestPdfs.fakePng()).endsWith(".png"));
        assertTrue(storage.saveFile("avatars", "avatar.jpeg", "application/octet-stream",
                TestPdfs.fakeJpg()).endsWith(".jpg"));
        byte[] webp = new byte[]{'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P', 0};
        assertTrue(storage.saveFile("avatars", "avatar.webp", "image/webp", webp).endsWith(".webp"));
        assertTrue(storage.saveFile("notes", "fallback.png", "image/gif", TestPdfs.fakePng()).endsWith(".png"));
    }

    @Test
    void validatesAllMaximumSizesAndCanReadOnlyRegularFiles() throws Exception {
        LocalFileStorage storage = new LocalFileStorage(tempDir);
        byte[] tooLargeAvatar = new byte[4 * 1024 * 1024 + 1];
        tooLargeAvatar[0] = (byte) 0x89;
        tooLargeAvatar[1] = 'P';
        tooLargeAvatar[2] = 'N';
        tooLargeAvatar[3] = 'G';
        assertThrows(DomainException.class,
                () -> storage.saveFile("avatars", "large.png", "image/png", tooLargeAvatar));

        byte[] tooLargeNoteImage = new byte[8 * 1024 * 1024 + 1];
        tooLargeNoteImage[0] = (byte) 0x89;
        tooLargeNoteImage[1] = 'P';
        tooLargeNoteImage[2] = 'N';
        tooLargeNoteImage[3] = 'G';
        assertThrows(DomainException.class,
                () -> storage.saveFile("notes", "large.png", "image/png", tooLargeNoteImage));

        byte[] tooLargePdf = new byte[10 * 1024 * 1024 + 1];
        tooLargePdf[0] = '%';
        tooLargePdf[1] = 'P';
        tooLargePdf[2] = 'D';
        tooLargePdf[3] = 'F';
        assertThrows(DomainException.class,
                () -> storage.saveFile("notes", "large.pdf", "application/pdf", tooLargePdf));

        assertThrows(DomainException.class, () -> storage.readFile(null));
        assertThrows(DomainException.class, () -> storage.readFile("/uploads/missing.bin"));
        Files.createDirectories(tempDir.resolve("notes"));
        assertThrows(DomainException.class, () -> storage.readFile("/uploads/notes"));
        assertThrows(DomainException.class, () -> storage.readFile("/uploads/../../outside"));
    }

    @Test
    void saveIoAndBestEffortDeleteFailuresAreHandledAsDesigned() throws Exception {
        Path occupiedFile = tempDir.resolve("occupied");
        Files.writeString(occupiedFile, "file");
        LocalFileStorage failing = new LocalFileStorage(occupiedFile);
        assertThrows(DomainException.class,
                () -> failing.saveFile("notes", "valid.png", "image/png", TestPdfs.fakePng()));

        LocalFileStorage storage = new LocalFileStorage(tempDir);
        assertDoesNotThrow(() -> storage.deleteFile(null));
        assertDoesNotThrow(() -> storage.deleteFile("relative/path"));
        assertDoesNotThrow(() -> storage.deleteFile("/uploads/../../outside"));
    }

    @Test
    void coversEveryImageSignatureByteAndReadIoFailure() throws Exception {
        LocalFileStorage storage = new LocalFileStorage(tempDir);
        assertMismatches(storage, "png", TestPdfs.fakePng(), 0, 1, 2, 3);
        assertMismatches(storage, "jpg", new byte[]{(byte) 0xff, (byte) 0xd8, (byte) 0xff, 0}, 0, 1, 2);
        assertMismatches(storage, "gif", new byte[]{'G', 'I', 'F', '8', '9', 'a', 0}, 0, 1, 2, 3);
        assertMismatches(storage, "webp",
                new byte[]{'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P', 0},
                0, 1, 2, 3, 8, 9, 10, 11);
        assertFalse(storage.hasImageSignature("bmp", new byte[]{1, 2, 3}));
        assertThrows(DomainException.class, () ->
                storage.saveFile("avatars", null, "application/octet-stream", TestPdfs.fakePng()));

        Path file = tempDir.resolve("read-error");
        Files.writeString(file, "present");
        LocalFileStorage readFailure = new LocalFileStorage(tempDir) {
            @Override
            byte[] readAllBytes(Path path) throws java.io.IOException {
                throw new java.io.IOException("simulated read failure");
            }
        };
        assertThrows(DomainException.class, () -> readFailure.readFile("/uploads/read-error"));
    }

    private void assertMismatches(LocalFileStorage storage, String extension, byte[] valid, int... positions) {
        for (int position : positions) {
            byte[] mismatched = Arrays.copyOf(valid, valid.length);
            mismatched[position] ^= 1;
            assertFalse(storage.hasImageSignature(extension, mismatched), extension + " byte " + position);
        }
    }
}
