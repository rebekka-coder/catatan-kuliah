package org.delcom.ifs25011springbootcatatankuliah.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.AdminNoteView;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.StudyStatus;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.User;
import org.delcom.ifs25011springbootcatatankuliah.usecase.AuthSession;
import org.delcom.ifs25011springbootcatatankuliah.usecase.AuthUseCase;
import org.delcom.ifs25011springbootcatatankuliah.usecase.LectureNoteUseCase;

@Route(value = "admin", layout = MainLayout.class)
@PageTitle("Panel Admin")
public class AdminView extends Div implements BeforeEnterObserver {

    private final AuthUseCase authUseCase;
    private final LectureNoteUseCase noteUseCase;

    private final Grid<User> usersGrid = new Grid<>(User.class, false);
    private final Grid<AdminNoteView> notesGrid = new Grid<>();
    private final TextField searchField = new TextField();
    private final ComboBox<StudyStatus> statusFilter = new ComboBox<>();

    public AdminView(AuthUseCase authUseCase, LectureNoteUseCase noteUseCase) {
        this.authUseCase = authUseCase;
        this.noteUseCase = noteUseCase;
        addClassName("ck-page");

        H1 heading = new H1("Panel Admin (Read-Only)");
        heading.addClassName("ck-greeting");
        Paragraph hint = new Paragraph("Admin hanya dapat melihat data pengguna dan catatan; tidak ada aksi ubah atau hapus.");
        hint.addClassName("ck-subtitle");

        usersGrid.addColumn(User::getId).setHeader("ID").setAutoWidth(true);
        usersGrid.addColumn(User::getFullName).setHeader("Nama Lengkap").setAutoWidth(true);
        usersGrid.addColumn(User::getUsername).setHeader("Username").setAutoWidth(true);
        usersGrid.addColumn(User::getEmail).setHeader("Email").setAutoWidth(true);
        usersGrid.addColumn(u -> u.getRole().name()).setHeader("Peran").setAutoWidth(true);
        usersGrid.setHeight("260px");

        searchField.setPlaceholder("Cari judul, mata kuliah, isi, atau penulis...");
        searchField.setClearButtonVisible(true);
        searchField.setValueChangeMode(ValueChangeMode.LAZY);
        searchField.addValueChangeListener(e -> refreshNotesGrid());

        statusFilter.setPlaceholder("Semua status");
        statusFilter.setItems(StudyStatus.values());
        statusFilter.setItemLabelGenerator(StudyStatus::getLabel);
        statusFilter.setClearButtonVisible(true);
        statusFilter.addValueChangeListener(e -> refreshNotesGrid());

        Div toolbar = new Div(searchField, statusFilter);
        toolbar.addClassName("ck-toolbar");

        notesGrid.addColumn(item -> item.note().getTitle()).setHeader("Judul").setAutoWidth(true);
        notesGrid.addColumn(item -> item.note().getCourseName()).setHeader("Mata Kuliah").setAutoWidth(true);
        notesGrid.addColumn(item -> item.authorName() + " (@" + item.authorUsername() + ")").setHeader("Penulis").setAutoWidth(true);
        notesGrid.addColumn(item -> item.note().getStudyStatus().getLabel()).setHeader("Status").setAutoWidth(true);
        notesGrid.addColumn(item -> item.note().sourceBadgeLabel()).setHeader("Sumber").setAutoWidth(true);
        notesGrid.addColumn(item -> UiSupport.formatDate(item.note().getCreatedAt())).setHeader("Dibuat").setAutoWidth(true);
        notesGrid.addComponentColumn(item -> new Button("Lihat", e -> NoteDetailDialog.open(
                item.note(), item.authorName() + " (@" + item.authorUsername() + ")", true, null))).setHeader("Aksi");
        notesGrid.setHeight("400px");

        H2 usersTitle = new H2("Pengguna Terdaftar");
        usersTitle.addClassName("ck-section-title");
        H2 notesTitle = new H2("Seluruh Catatan Pengguna");
        notesTitle.addClassName("ck-section-title");

        Main main = new Main(new Div(heading, hint), usersTitle, usersGrid, notesTitle, toolbar, notesGrid);
        main.getStyle().set("display", "flex").set("flex-direction", "column").set("gap", "18px");
        add(main);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        AuthSession session = VaadinSessionContext.getCurrentSession();
        if (session == null) {
            event.forwardTo(LoginView.class);
            return;
        }
        if (!session.isAdmin()) {
            event.forwardTo(DashboardView.class);
            return;
        }
        usersGrid.setItems(authUseCase.listAllUsers(session));
        refreshNotesGrid();
    }

    private void refreshNotesGrid() {
        AuthSession session = VaadinSessionContext.getCurrentSession();
        if (session == null || !session.isAdmin()) {
            return;
        }
        notesGrid.setItems(noteUseCase.listAllNotesForAdmin(session, searchField.getValue(), statusFilter.getValue()));
    }
}
