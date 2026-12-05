package org.delcom.ifs25011springbootcatatankuliah.adapter.storage;

import org.delcom.ifs25011springbootcatatankuliah.domain.exception.DomainException;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.FileStorage;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

public class LocalFileStorage implements FileStorage {

    private static final long MAX_IMAGE_BYTES = 4L * 1024 * 1024;
    private static final long MAX_PDF_BYTES = 10L * 1024 * 1024;

    private static final Map<String, String> IMAGE_MIME_EXT = Map.of(
            "image/png", "png",
            "image/jpeg", "jpg",
            "image/jpg", "jpg",
            "image/webp", "webp",
            "image/gif", "gif"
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
        long maxBytes = "pdf".equals(ext) ? MAX_PDF_BYTES : MAX_IMAGE_BYTES;
        if (data.length > maxBytes) {
            throw new DomainException("pdf".equals(ext)
                    ? "Ukuran file PDF maksimal 10 MB."
                    : "Ukuran gambar maksimal 4 MB.");
        }

        if ("pdf".equals(ext)) {
            if (data.length < 4 || !new String(data, 0, 4, StandardCharsets.US_ASCII).equals("%PDF")) {
                throw new DomainException("File yang diunggah bukan dokumen PDF yang valid.");
            }
        }

        try {
            Path targetDir = rootDir.resolve(subfolder).normalize();
            if (!targetDir.startsWith(rootDir)) {
                throw new DomainException("Direktori penyimpanan tidak valid.");
            }
            Files.createDirectories(targetDir);
            String filename = UUID.randomUUID() + "." + ext;
            Path targetFile = targetDir.resolve(filename).normalize();
            if (!targetFile.startsWith(targetDir)) {
                throw new DomainException("Lokasi file tidak valid.");
            }
            Files.write(targetFile, data);
            return "/uploads/" + subfolder + "/" + filename;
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
            return Files.readAllBytes(resolved);
        } catch (IOException e) {
            throw new DomainException("Gagal membaca file lampiran.", e);
        }
    }

    @Override
    public void deleteFile(String relativeUrl) {
        if (relativeUrl == null || !relativeUrl.startsWith("/uploads/")) {
            return;
        }
        try {
            Path resolved = resolveSafePath(relativeUrl);
            Files.deleteIfExists(resolved);
        } catch (Exception ignored) {
            // Abaikan error saat pembersihan file lama
        }
    }

    private Path resolveSafePath(String relativeUrl) {
        if (relativeUrl == null || !relativeUrl.startsWith("/uploads/")) {
            throw new DomainException("Path lampiran tidak valid.");
        }
        String rel = relativeUrl.substring("/uploads/".length());
        Path resolved = rootDir.resolve(rel).normalize();
        if (!resolved.startsWith(rootDir)) {
            throw new DomainException("Akses path lampiran ditolak.");
        }
        return resolved;
    }

    private String resolveExtension(String subfolder, String filename, String contentType) {
        if (contentType != null) {
            String normalizedMime = contentType.toLowerCase().trim();
            if (IMAGE_MIME_EXT.containsKey(normalizedMime)) {
                return IMAGE_MIME_EXT.get(normalizedMime);
            }
            if ("notes".equals(subfolder) && "application/pdf".equals(normalizedMime)) {
                return "pdf";
            }
        }
        if (filename != null && filename.contains(".")) {
            String ext = filename.substring(filename.lastIndexOf('.') + 1).toLowerCase().trim();
            if (ext.equals("png") || ext.equals("jpg") || ext.equals("jpeg") || ext.equals("webp") || ext.equals("gif")) {
                return ext.equals("jpeg") ? "jpg" : ext;
            }
            if ("notes".equals(subfolder) && ext.equals("pdf")) {
                return "pdf";
            }
        }
        throw new DomainException("avatars".equals(subfolder)
                ? "Foto profil harus berupa gambar PNG, JPG, WEBP, atau GIF."
                : "Lampiran harus berupa gambar (PNG, JPG, WEBP, GIF) atau dokumen PDF.");
    }
}
