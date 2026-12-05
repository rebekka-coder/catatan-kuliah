package org.delcom.ifs25011springbootcatatankuliah.domain.port;

public interface PasswordHasher {

    String hash(String rawPassword);

    boolean verify(String rawPassword, String storedHash);
}
