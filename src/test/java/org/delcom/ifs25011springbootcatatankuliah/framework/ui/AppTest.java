package org.delcom.ifs25011springbootcatatankuliah.framework.ui;

import com.github.mvysny.kaributesting.v10.MockVaadin;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.router.BeforeEnterEvent;
import org.delcom.ifs25011springbootcatatankuliah.adapter.ai.InMemoryAiAssistant;
import org.delcom.ifs25011springbootcatatankuliah.adapter.pdf.PdfBoxTextExtractor;
import org.delcom.ifs25011springbootcatatankuliah.adapter.persistence.inmemory.InMemoryLectureNoteRepository;
import org.delcom.ifs25011springbootcatatankuliah.adapter.persistence.inmemory.InMemoryUserRepository;
import org.delcom.ifs25011springbootcatatankuliah.adapter.security.Pbkdf2PasswordHasher;
import org.delcom.ifs25011springbootcatatankuliah.adapter.storage.LocalFileStorage;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.Role;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.YoutubeTranscriptPort;
import org.delcom.ifs25011springbootcatatankuliah.framework.view.AboutView;
import org.delcom.ifs25011springbootcatatankuliah.usecase.AiAssistantUseCase;
import org.delcom.ifs25011springbootcatatankuliah.usecase.AuthSession;
import org.delcom.ifs25011springbootcatatankuliah.usecase.AuthUseCase;
import org.delcom.ifs25011springbootcatatankuliah.usecase.LectureNoteUseCase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

class AppTest {

    @TempDir
    Path tempDir;

    private InMemoryUserRepository users;
    private LectureNoteUseCase notes;
    private AuthUseCase auth;
    private AiAssistantUseCase ai;

    @BeforeEach
    void setUp() {
        MockVaadin.setup();
        users = new InMemoryUserRepository();
        InMemoryLectureNoteRepository noteRepository = new InMemoryLectureNoteRepository(users);
        LocalFileStorage files = new LocalFileStorage(tempDir);
        auth = new AuthUseCase(users, new Pbkdf2PasswordHasher());
        YoutubeTranscriptPort transcripts = id -> "transkrip";
        notes = new LectureNoteUseCase(noteRepository, files, new PdfBoxTextExtractor(), transcripts);
        ai = new AiAssistantUseCase(new InMemoryAiAssistant(), noteRepository, files);
    }

    @AfterEach
    void tearDown() {
        VaadinSessionContext.setCurrentSession(null);
        MockVaadin.tearDown();
    }

    @Test
    void constructsPrimaryViewsAndShowsLoginAndRegisterForms() {
        LoginView login = new LoginView(auth);
        assertTrue(textOf(login).contains("Masuk"));
        assertTrue(textOf(login).contains("Daftar"));

        AboutView about = new AboutView();
        assertTrue(textOf(about).contains("Tentang NgeNotes"));

        VaadinSessionContext.setCurrentSession(userSession());
        DashboardView dashboard = new DashboardView(notes);
        dashboard.refresh();
        assertTrue(textOf(dashboard).contains("Halo, Mahasiswa!"));

        NotesView notesView = new NotesView(notes);
        AiAssistantView aiView = new AiAssistantView(notes, ai);
        AdminView adminView = new AdminView(auth, notes);
        assertTrue(textOf(notesView).contains("Semua Catatan"));
        assertTrue(textOf(aiView).contains("Asisten AI Terpandu"));
        assertTrue(textOf(adminView).contains("Panel Admin"));
    }

    @Test
    void guestsAreForwardedToLoginFromUserRoutes() {
        VaadinSessionContext.setCurrentSession(null);
        BeforeEnterEvent dashboardEvent = mock(BeforeEnterEvent.class);
        new DashboardView(notes).beforeEnter(dashboardEvent);
        verify(dashboardEvent).forwardTo(LoginView.class);

        BeforeEnterEvent notesEvent = mock(BeforeEnterEvent.class);
        new NotesView(notes).beforeEnter(notesEvent);
        verify(notesEvent).forwardTo(LoginView.class);

        BeforeEnterEvent aiEvent = mock(BeforeEnterEvent.class);
        new AiAssistantView(notes, ai).beforeEnter(aiEvent);
        verify(aiEvent).forwardTo(LoginView.class);
    }

    @Test
    void adminsAreForwardedAwayFromUserRoutesAndUsersCannotOpenAdmin() {
        VaadinSessionContext.setCurrentSession(adminSession());
        BeforeEnterEvent dashboardEvent = mock(BeforeEnterEvent.class);
        new DashboardView(notes).beforeEnter(dashboardEvent);
        verify(dashboardEvent).forwardTo(AdminView.class);

        BeforeEnterEvent notesEvent = mock(BeforeEnterEvent.class);
        new NotesView(notes).beforeEnter(notesEvent);
        verify(notesEvent).forwardTo(AdminView.class);

        BeforeEnterEvent aiEvent = mock(BeforeEnterEvent.class);
        new AiAssistantView(notes, ai).beforeEnter(aiEvent);
        verify(aiEvent).forwardTo(AdminView.class);

        VaadinSessionContext.setCurrentSession(userSession());
        BeforeEnterEvent adminEvent = mock(BeforeEnterEvent.class);
        new AdminView(auth, notes).beforeEnter(adminEvent);
        verify(adminEvent).forwardTo(DashboardView.class);
    }

    @Test
    void adminRouteLoadsDataForAdmin() {
        auth.ensureInitialAdmin("admin", "password");
        VaadinSessionContext.setCurrentSession(auth.login("admin", "password"));
        BeforeEnterEvent adminEvent = mock(BeforeEnterEvent.class);
        new AdminView(auth, notes).beforeEnter(adminEvent);
        verify(adminEvent, never()).forwardTo(any(Class.class));
    }

    private AuthSession userSession() {
        return new AuthSession(1L, "user-uid", "student", "student@example.test",
                "Mahasiswa Contoh", Role.USER, null);
    }

    private AuthSession adminSession() {
        return new AuthSession(2L, "admin-uid", "admin", "admin@example.test",
                "Admin Contoh", Role.ADMIN, null);
    }

    private String textOf(Component component) {
        StringBuilder text = new StringBuilder(component.getElement().getText());
        component.getChildren().forEach(child -> text.append(textOf(child)));
        return text.toString();
    }
}
