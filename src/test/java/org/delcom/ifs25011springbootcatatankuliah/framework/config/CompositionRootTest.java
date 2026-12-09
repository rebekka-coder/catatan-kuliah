package org.delcom.ifs25011springbootcatatankuliah.framework.config;

import tools.jackson.databind.ObjectMapper;
import org.delcom.ifs25011springbootcatatankuliah.adapter.persistence.inmemory.InMemoryUserRepository;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.AiAssistantPort;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.FileStorage;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.LectureNoteRepository;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.PasswordHasher;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.PdfTextExtractor;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.UserRepository;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.YoutubeTranscriptPort;
import org.delcom.ifs25011springbootcatatankuliah.usecase.AuthUseCase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.ApplicationArguments;
import org.springframework.jdbc.core.JdbcTemplate;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class CompositionRootTest {

    @TempDir
    Path tempDir;

    @Test
    void createsAllAdaptersAndUseCasesAndRunsInitialAdminInitializer() throws Exception {
        CompositionRoot root = new CompositionRoot();
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        UserRepository users = root.userRepository(jdbc);
        LectureNoteRepository notes = root.lectureNoteRepository(jdbc);
        PasswordHasher hasher = root.passwordHasher();
        FileStorage files = root.fileStorage(tempDir.toString());
        PdfTextExtractor pdf = root.pdfTextExtractor();
        YoutubeTranscriptPort youtube = root.youtubeTranscriptPort();
        AiAssistantPort assistant = root.aiAssistantPort("https://example.test/v1", "", "model", new ObjectMapper());

        assertNotNull(users);
        assertNotNull(notes);
        assertNotNull(hasher);
        assertNotNull(files);
        assertNotNull(pdf);
        assertNotNull(youtube);
        assertNotNull(assistant);

        InMemoryUserRepository inMemoryUsers = new InMemoryUserRepository();
        AuthUseCase auth = new AuthUseCase(inMemoryUsers, hasher);
        assertNotNull(root.authUseCase(users, hasher));
        assertNotNull(root.profileUseCase(users, hasher, files));
        assertNotNull(root.lectureNoteUseCase(notes, files, pdf, youtube));
        assertNotNull(root.aiAssistantUseCase(assistant, notes, files));
        root.initialAdminRunner(auth, "root", "secret1").run(mock(ApplicationArguments.class));
        assertTrue(auth.login("root", "secret1").isAdmin());
    }
}
