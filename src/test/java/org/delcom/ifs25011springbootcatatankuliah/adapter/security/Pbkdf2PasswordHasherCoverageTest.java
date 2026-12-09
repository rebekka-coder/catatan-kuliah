package org.delcom.ifs25011springbootcatatankuliah.adapter.security;

import javax.crypto.SecretKeyFactory;
import java.security.GeneralSecurityException;
import java.security.NoSuchAlgorithmException;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class Pbkdf2PasswordHasherCoverageTest {

    private final Pbkdf2PasswordHasher hasher = new Pbkdf2PasswordHasher();

    @Test
    void hashesAndVerifiesPasswordsAndRejectsMalformedInputs() {
        assertThrows(IllegalArgumentException.class, () -> hasher.hash(null));
        assertThrows(IllegalArgumentException.class, () -> hasher.hash(""));
        String encoded = hasher.hash("correct horse");
        assertTrue(encoded.contains(":"));
        assertTrue(hasher.verify("correct horse", encoded));
        assertFalse(hasher.verify("incorrect", encoded));
        assertFalse(hasher.verify(null, encoded));
        assertFalse(hasher.verify("password", null));
        assertFalse(hasher.verify("password", "no-separator"));
        assertFalse(hasher.verify("password", ":abcd"));
        assertFalse(hasher.verify("password", "abcd:"));
        assertFalse(hasher.verify("password", "not-hex:also-not-hex"));
    }

    @Test
    void reportsCryptographicProviderFailures() {
        Pbkdf2PasswordHasher unavailableProvider = new Pbkdf2PasswordHasher() {
            @Override
            SecretKeyFactory createKeyFactory() throws GeneralSecurityException {
                throw new NoSuchAlgorithmException("simulated unavailable provider");
            }
        };
        assertThrows(IllegalStateException.class, () -> unavailableProvider.hash("password"));
    }
}
