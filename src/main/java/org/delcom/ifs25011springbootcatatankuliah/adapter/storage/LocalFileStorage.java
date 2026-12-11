package org.delcom.ifs25011springbootcatatankuliah.adapter.storage;

import org.delcom.ifs25011springbootcatatankuliah.domain.exception.DomainException;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.FileStorage;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class LocalFileStorage implements FileStorage {

    private static final String UPLOADS_PREFIX = "/uploads/";
    private static final long MAX_AVATAR_BYTES = 4L * 1024 * 1024;
    private static final long MAX_NOTE_IMAGE_BYTES = 8L * 1024 * 1024;
    private static final long MAX_PDF_BYTES = 10L * 1024 * 1024;

    private static final Map<String, String> MIME_EXT = Map.of(
            "image/png", "png",
            "image/jpeg", "jpg",
            "image/jpg", "jpg",
            "image/webp", "webp",
            "image/gif", "gif",
            "application/pdf", "pdf"
    );

    private final Path rootDir;

    public LocalFileStorage(Path rootDir) {
        this.rootDir = rootDir.toAbsolutePath().normalize();
    }

    @Override
    public String saveFile(String subfolder, String originalFilename, String contentType, byte[] data) {
        if (!"avatars".equals(subfolder) && !"notes".equals(subfolder)) {
            throw new DomainException("Subfolder penyimpanan tidak valid.");
        }
        if (data == null || data.length == 0) {
            throw new DomainException("File tidak boleh kosong.");
        }

        String ext = resolveExtension(subfolder, originalFilename, contentType);
        validateSizeAndSignature(subfolder, ext, data);

        try {
            Path targetDir = rootDir.resolve(subfolder).normalize();
            Files.createDirectories(targetDir);
            String filename = UUID.randomUUID() + "." + ext;
            Path targetFile = targetDir.resolve(filename).normalize();
            Files.write(targetFile, data);
            return UPLOADS_PREFIX + subfolder + "/" + filename;
        } catch (IOException e) {
            throw new DomainException("Gagal menyimpan file ke penyimpanan lokal.", e);
        }
    }

    @Override
    public byte[] readFile(String relativeUrl) {
        Path resolved = resolveSafePath(relativeUrl);
        try {
            if (!Files.isRegularFile(resolved)) {
                throw new DomainException("File tidak ditemukan.");
            }
            return readAllBytes(resolved);
        } catch (IOException e) {
            throw new DomainException("Gagal membaca file lampiran.", e);
        }
    }

    byte[] readAllBytes(Path path) throws IOException {
        return Files.readAllBytes(path);
    }

    @Override
    public void deleteFile(String relativeUrl) {
        if (relativeUrl == null || !relativeUrl.startsWith(UPLOADS_PREFIX)) {
            return;
        }
        try {
            Files.deleteIfExists(resolveSafePath(relativeUrl));
        } catch (Exception ignored) {
            // Pembersihan file lama bersifat best-effort.
        }
    }

    private void validateSizeAndSignature(String subfolder, String ext, byte[] data) {
        if ("pdf".equals(ext)) {
            if (data.length > MAX_PDF_BYTES) {
                throw new DomainException("Ukuran file PDF maksimal 10 MB.");
            }
            if (data.length < 4 || !new String(data, 0, 4, StandardCharsets.US_ASCII).equals("%PDF")) {
                throw new DomainException("File yang diunggah bukan dokumen PDF yang valid.");
            }
            return;
        }
        long max = "avatars".equals(subfolder) ? MAX_AVATAR_BYTES : MAX_NOTE_IMAGE_BYTES;
        if (data.length > max) {
            throw new DomainException("Ukuran gambar maksimal " + (max / (1024 * 1024)) + " MB.");
        }
        if (!hasImageSignature(ext, data)) {
            throw new DomainException("Isi file tidak cocok dengan format gambar " + ext.toUpperCase(Locale.ROOT) + ".");
        }
    }

    boolean hasImageSignature(String ext, byte[] d) {
        return switch (ext) {
            case "png" -> d.length > 8 && (d[0] & 0xFF) == 0x89 && d[1] == 'P' && d[2] == 'N' && d[3] == 'G';
            case "jpg" -> d.length > 3 && (d[0] & 0xFF) == 0xFF && (d[1] & 0xFF) == 0xD8 && (d[2] & 0xFF) == 0xFF;
            case "gif" -> d.length > 6 && d[0] == 'G' && d[1] == 'I' && d[2] == 'F' && d[3] == '8';
            case "webp" -> d.length > 12 && d[0] == 'R' && d[1] == 'I' && d[2] == 'F' && d[3] == 'F'
                    && d[8] == 'W' && d[9] == 'E' && d[10] == 'B' && d[11] == 'P';
            default -> false;
        };
    }

    private Path resolveSafePath(String relativeUrl) {
        if (relativeUrl == null || !relativeUrl.startsWith(UPLOADS_PREFIX)) {
            throw new DomainException("Path lampiran tidak valid.");
        }
        String rel = relativeUrl.substring(UPLOADS_PREFIX.length());
        Path resolved = rootDir.resolve(rel).normalize();
        if (!resolved.startsWith(rootDir)) {
            throw new DomainException("Akses path lampiran ditolak.");
        }
        return resolved;
    }

    private String resolveExtension(String subfolder, String filename, String contentType) {
        boolean notes = "notes".equals(subfolder);

        String fromMime = null;
        if (contentType != null) {
            fromMime = MIME_EXT.get(contentType.toLowerCase(Locale.ROOT).trim());
        }
        String fromName = null;
        if (filename != null && filename.contains(".")) {
            String ext = filename.substring(filename.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT).trim();
            fromName = normalizeNameExtension(ext);
        }

        String ext = fromMime != null ? fromMime : fromName;
        if (ext != null && isAllowed(notes, ext)) {
            return ext;
        }
        if (fromName != null && isAllowed(notes, fromName)) {
            return fromName;
        }
        throw new DomainException(notes
                ? "Materi harus berupa dokumen PDF atau gambar JPG/PNG."
                : "Foto profil harus berupa gambar PNG, JPG, WEBP, atau GIF.");
    }

    private static String normalizeNameExtension(String ext) {
        if (ext.equals("jpeg")) {
            return "jpg";
        }
        return MIME_EXT.containsValue(ext) ? ext : null;
    }

    private boolean isAllowed(boolean notes, String ext) {
        if (notes) {
            return ext.equals("pdf") || ext.equals("png") || ext.equals("jpg");
        }
        return ext.equals("png") || ext.equals("jpg") || ext.equals("webp") || ext.equals("gif");
    }
}
