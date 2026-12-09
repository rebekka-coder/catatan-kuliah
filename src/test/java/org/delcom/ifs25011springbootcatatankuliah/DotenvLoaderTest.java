package org.delcom.ifs25011springbootcatatankuliah;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class DotenvLoaderTest {

    @TempDir
    Path tempDir;

    @AfterEach
    void clearProperties() {
        for (String key : new String[]{"DOTENV_DOUBLE", "DOTENV_SINGLE", "DOTENV_RAW", "DOTENV_EMPTY", "DOTENV_EXISTING",
                "DOTENV_UNCLOSED_DOUBLE", "DOTENV_UNCLOSED_SINGLE", "app.env-file"}) {
            System.clearProperty(key);
        }
    }

    @Test
    void loadsSupportedLinesAndPreservesExistingProperties() throws Exception {
        System.setProperty("DOTENV_EXISTING", "preserved");
        Path env = tempDir.resolve("vars.env");
        Files.writeString(env, """
                # comment

                export DOTENV_DOUBLE="quoted value"
                DOTENV_SINGLE='another value'
                DOTENV_RAW= raw value
                DOTENV_EMPTY=
                DOTENV_EXISTING=replaced
                PATH=should-not-be-loaded
                no-equals
                =missing-key
                   =blank-key
                DOTENV_UNCLOSED_DOUBLE="unclosed
                DOTENV_UNCLOSED_SINGLE='unclosed
                """);

        DotenvLoader.load(env);
        assertEquals("quoted value", System.getProperty("DOTENV_DOUBLE"));
        assertEquals("another value", System.getProperty("DOTENV_SINGLE"));
        assertEquals("raw value", System.getProperty("DOTENV_RAW"));
        assertEquals("preserved", System.getProperty("DOTENV_EXISTING"));
        assertNull(System.getProperty("PATH"));
        assertNull(System.getProperty("no-equals"));
    }

    @Test
    void ignoresMissingNonRegularAndUnreadableUtf8Files() throws Exception {
        DotenvLoader.load((Path) null);
        DotenvLoader.load(tempDir);
        Path invalidUtf8 = tempDir.resolve("invalid.env");
        Files.write(invalidUtf8, new byte[]{(byte) 0xC3, 0x28});
        assertDoesNotThrow(() -> DotenvLoader.load(invalidUtf8));
        assertNull(System.getProperty("DOTENV_INVALID"));
    }

    @Test
    void defaultPathEntryPointUsesConfiguredFileWithoutReadingLocalSecrets() throws Exception {
        Path env = tempDir.resolve("configured.env");
        Files.writeString(env, "DOTENV_DOUBLE=from-configured-path\n");
        System.setProperty("app.env-file", env.toString());
        DotenvLoader.load();
        assertEquals("from-configured-path", System.getProperty("DOTENV_DOUBLE"));
    }
}
