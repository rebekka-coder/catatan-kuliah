package org.delcom.ifs25011springbootcatatankuliah.framework.web;

import org.delcom.ifs25011springbootcatatankuliah.domain.exception.DomainException;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.FileStorage;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FileServeControllerTest {

    @Test
    void servesSupportedFilesAndUsesMatchingMediaTypes() {
        FileServeController controller = new FileServeController(storage(false));
        assertEquals("image/png", controller.serveFile("notes", "a.PNG").getHeaders().getContentType().toString());
        assertEquals("image/jpeg", controller.serveFile("avatars", "a.jpg").getHeaders().getContentType().toString());
        assertEquals("image/jpeg", controller.serveFile("notes", "a.JPEG").getHeaders().getContentType().toString());
        assertEquals("image/gif", controller.serveFile("avatars", "a.gif").getHeaders().getContentType().toString());
        assertEquals("image/webp", controller.serveFile("avatars", "a.webp").getHeaders().getContentType().toString());
        assertEquals("application/pdf", controller.serveFile("notes", "a.pdf").getHeaders().getContentType().toString());
        assertEquals("application/octet-stream",
                controller.serveFile("notes", "a.unknown").getHeaders().getContentType().toString());
        assertEquals("public, max-age=3600",
                controller.serveFile("notes", "a.bin").getHeaders().getCacheControl());
        assertArrayEquals(new byte[]{1, 2}, controller.serveFile("notes", "a.bin").getBody());
    }

    @Test
    void rejectsUnsupportedPathsAndReturnsNotFoundForDomainErrors() {
        FileServeController controller = new FileServeController(storage(true));
        assertEquals(400, controller.serveFile("other", "x.png").getStatusCode().value());
        assertEquals(400, controller.serveFile("notes", "../x.png").getStatusCode().value());
        assertEquals(404, controller.serveFile("notes", "missing.png").getStatusCode().value());
    }

    private FileStorage storage(boolean fail) {
        return new FileStorage() {
            @Override
            public String saveFile(String subfolder, String originalFilename, String contentType, byte[] data) {
                throw new UnsupportedOperationException();
            }

            @Override
            public byte[] readFile(String relativeUrl) {
                if (fail) {
                    throw new DomainException("not found");
                }
                return new byte[]{1, 2};
            }

            @Override
            public void deleteFile(String relativeUrl) {
                throw new UnsupportedOperationException();
            }
        };
    }
}
