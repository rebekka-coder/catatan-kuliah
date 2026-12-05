package org.delcom.ifs25011springbootcatatankuliah.domain.port;

public interface FileStorage {

    /**
     * Menyimpan file unggahan ke subfolder ('avatars' atau 'notes') dan mengembalikan URL relatif, misalnya /uploads/notes/uuid.png.
     */
    String saveFile(String subfolder, String originalFilename, String contentType, byte[] data);

    byte[] readFile(String relativeUrl);

    void deleteFile(String relativeUrl);
}
