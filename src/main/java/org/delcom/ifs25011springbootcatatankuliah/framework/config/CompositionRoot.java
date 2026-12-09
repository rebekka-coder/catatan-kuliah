package org.delcom.ifs25011springbootcatatankuliah.framework.config;

import tools.jackson.databind.ObjectMapper;
import org.delcom.ifs25011springbootcatatankuliah.adapter.ai.OpenAiAssistantAdapter;
import org.delcom.ifs25011springbootcatatankuliah.adapter.pdf.PdfBoxTextExtractor;
import org.delcom.ifs25011springbootcatatankuliah.adapter.persistence.jdbc.JdbcLectureNoteRepository;
import org.delcom.ifs25011springbootcatatankuliah.adapter.persistence.jdbc.JdbcUserRepository;
import org.delcom.ifs25011springbootcatatankuliah.adapter.security.Pbkdf2PasswordHasher;
import org.delcom.ifs25011springbootcatatankuliah.adapter.storage.LocalFileStorage;
import org.delcom.ifs25011springbootcatatankuliah.adapter.youtube.YoutubeTranscriptAdapter;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.AiAssistantPort;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.FileStorage;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.LectureNoteRepository;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.PasswordHasher;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.PdfTextExtractor;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.UserRepository;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.YoutubeTranscriptPort;
import org.delcom.ifs25011springbootcatatankuliah.usecase.AiAssistantUseCase;
import org.delcom.ifs25011springbootcatatankuliah.usecase.AuthUseCase;
import org.delcom.ifs25011springbootcatatankuliah.usecase.LectureNoteUseCase;
import org.delcom.ifs25011springbootcatatankuliah.usecase.ProfileUseCase;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import java.nio.file.Path;

@Configuration
public class CompositionRoot {

    @Bean
    public UserRepository userRepository(JdbcTemplate jdbcTemplate) {
        return new JdbcUserRepository(jdbcTemplate);
    }

    @Bean
    public LectureNoteRepository lectureNoteRepository(JdbcTemplate jdbcTemplate) {
        return new JdbcLectureNoteRepository(jdbcTemplate);
    }

    @Bean
    public PasswordHasher passwordHasher() {
        return new Pbkdf2PasswordHasher();
    }

    @Bean
    public FileStorage fileStorage(@Value("${app.upload-dir:uploads}") String uploadDir) {
        return new LocalFileStorage(Path.of(uploadDir));
    }

    @Bean
    public PdfTextExtractor pdfTextExtractor() {
        return new PdfBoxTextExtractor();
    }

    @Bean
    public YoutubeTranscriptPort youtubeTranscriptPort() {
        return new YoutubeTranscriptAdapter();
    }

    @Bean
    public AiAssistantPort aiAssistantPort(
            @Value("${app.ai.endpoint:https://api.openai.com/v1}") String endpoint,
            @Value("${app.ai.api-key:}") String apiKey,
            @Value("${app.ai.model:gpt-4o-mini}") String model,
            ObjectMapper objectMapper
    ) {
        return new OpenAiAssistantAdapter(endpoint, apiKey, model, objectMapper);
    }

    @Bean
    public AuthUseCase authUseCase(UserRepository userRepository, PasswordHasher passwordHasher) {
        return new AuthUseCase(userRepository, passwordHasher);
    }

    @Bean
    public ProfileUseCase profileUseCase(
            UserRepository userRepository,
            PasswordHasher passwordHasher,
            FileStorage fileStorage
    ) {
        return new ProfileUseCase(userRepository, passwordHasher, fileStorage);
    }

    @Bean
    public LectureNoteUseCase lectureNoteUseCase(
            LectureNoteRepository lectureNoteRepository,
            FileStorage fileStorage,
            PdfTextExtractor pdfTextExtractor,
            YoutubeTranscriptPort youtubeTranscriptPort
    ) {
        return new LectureNoteUseCase(lectureNoteRepository, fileStorage, pdfTextExtractor, youtubeTranscriptPort);
    }

    @Bean
    public AiAssistantUseCase aiAssistantUseCase(
            AiAssistantPort aiAssistantPort,
            LectureNoteRepository lectureNoteRepository,
            FileStorage fileStorage
    ) {
        return new AiAssistantUseCase(aiAssistantPort, lectureNoteRepository, fileStorage);
    }

    @Bean
    public ApplicationRunner initialAdminRunner(
            AuthUseCase authUseCase,
            @Value("${app.admin.username:}") String adminUsername,
            @Value("${app.admin.password:}") String adminPassword
    ) {
        return args -> authUseCase.ensureInitialAdmin(adminUsername, adminPassword);
    }
}
