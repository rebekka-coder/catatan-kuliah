package org.delcom.ifs25011springbootcatatankuliah.framework.web;

import org.delcom.ifs25011springbootcatatankuliah.domain.exception.DomainException;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.FileStorage;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/uploads")
public class FileServeController {

    private final FileStorage fileStorage;

    public FileServeController(FileStorage fileStorage) {
        this.fileStorage = fileStorage;
    }

    @GetMapping("/{subfolder}/{filename}")
    public ResponseEntity<byte[]> serveFile(
            @PathVariable String subfolder,
            @PathVariable String filename
    ) {
        if ((!"avatars".equals(subfolder) && !"notes".equals(subfolder)) || filename.contains("..")) {
            return ResponseEntity.badRequest().build();
        }
        try {
            byte[] data = fileStorage.readFile("/uploads/" + subfolder + "/" + filename);
            MediaType mediaType = resolveMediaType(filename);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CACHE_CONTROL, "public, max-age=3600")
                    .contentType(mediaType)
                    .body(data);
        } catch (DomainException e) {
            return ResponseEntity.notFound().build();
        }
    }

    private MediaType resolveMediaType(String filename) {
        String lower = filename.toLowerCase();
        if (lower.endsWith(".png")) return MediaType.IMAGE_PNG;
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return MediaType.IMAGE_JPEG;
        if (lower.endsWith(".gif")) return MediaType.IMAGE_GIF;
        if (lower.endsWith(".webp")) return MediaType.parseMediaType("image/webp");
        if (lower.endsWith(".pdf")) return MediaType.APPLICATION_PDF;
        return MediaType.APPLICATION_OCTET_STREAM;
    }
}
