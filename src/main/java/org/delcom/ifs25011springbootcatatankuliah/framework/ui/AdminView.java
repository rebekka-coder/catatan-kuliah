package org.delcom.ifs25011springbootcatatankuliah.framework.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.AdminNoteView;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.LectureNote;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.NoteStatus;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.User;
import org.delcom.ifs25011springbootcatatankuliah.usecase.AuthSession;
import org.delcom.ifs25011springbootcatatankuliah.usecase.AuthUseCase;
import org.delcom.ifs25011springbootcatatankuliah.usecase.LectureNoteUseCase;

@Route(value = "admin", layout = MainLayout.class)
@PageTitle("Panel Admin | Catatan Kuliah")
public class AdminView extends VerticalLayout implements BeforeEnterObserver {

    private final AuthUseCase authUseCase;
    private final LectureNoteUseCase noteUseCase;

    private final Grid<User> usersGrid = new Grid<>(User.class, false);
    private final Grid<AdminNoteView> notesGrid = new Grid<>();
    private final TextField searchField = new TextField();
    private final ComboBox<NoteStatus> statusFilter = new ComboBox<>();

    public AdminView(AuthUseCase authUseCase, LectureNoteUseCase noteUseCase) {
        this.authUseCase = authUseCase;
        this.noteUseCase = noteUseCase;

        setSizeFull();
        setPadding(true);
        setSpacing(true);

        H2 heading = new H2("Panel Admin (Read-Only)");

        H3 usersTitle = new H3("Daftar Pengguna Terdaftar");
        usersGrid.addColumn(User::getId).setHeader("ID").setAutoWidth(true);
        usersGrid.addColumn(User::getFullName).setHeader("Nama Lengkap").setAutoWidth(true);
        usersGrid.addColumn(User::getUsername).setHeader("Username").setAutoWidth(true);
        usersGrid.addColumn(User::getEmail).setHeader("Email").setAutoWidth(true);
        usersGrid.addColumn(u -> u.getRole().name()).setHeader("Peran").setAutoWidth(true);
        usersGrid.setHeight("240px");

        H3 notesTitle = new H3("Seluruh Catatan Pengguna");
        searchField.setPlaceholder("Cari judul, mata kuliah, atau penulis...");
        searchField.setClearButtonVisible(true);
        searchField.setValueChangeMode(ValueChangeMode.LAZY);
        searchField.setWidth("300px");
        searchField.addValueChangeListener(e -> refreshNotesGrid());

        statusFilter.setPlaceholder("Semua Status");
        statusFilter.setItems(NoteStatus.values());
        statusFilter.setItemLabelGenerator(NoteStatus::getLabel);
        statusFilter.setClearButtonVisible(true);
        statusFilter.addValueChangeListener(e -> refreshNotesGrid());

        HorizontalLayout filterBar = new HorizontalLayout(searchField, statusFilter);

        notesGrid.addColumn(item -> item.note().getTitle()).setHeader("Judul").setAutoWidth(true);
        notesGrid.addColumn(item -> item.note().getCourseName()).setHeader("Mata Kuliah").setAutoWidth(true);
        notesGrid.addColumn(item -> item.authorName() + " (@" + item.authorUsername() + ")").setHeader("Penulis").setAutoWidth(true);
        notesGrid.addColumn(item -> item.note().getStatus().getLabel()).setHeader("Status").setAutoWidth(true);
        notesGrid.addColumn(item -> item.note().getLectureDate()).setHeader("Tanggal").setAutoWidth(true);
        notesGrid.addComponentColumn(item -> new Button("Lihat", e -> openReadOnlyDetail(item))).setHeader("Aksi");
        notesGrid.setHeight("340px");

        add(heading, usersTitle, usersGrid, notesTitle, filterBar, notesGrid);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        AuthSession session = VaadinSessionContext.getCurrentSession();
        if (session == null) {
            event.forwardTo(LoginView.class);
            return;
        }
        if (!session.isAdmin()) {
            event.forwardTo(NotesView.class);
            return;
        }
        usersGrid.setItems(authUseCase.listAllUsers(session));
        refreshNotesGrid();
    }

    private void refreshNotesGrid() {
        AuthSession session = VaadinSessionContext.getCurrentSession();
        if (session == null || !session.isAdmin()) return;
        notesGrid.setItems(noteUseCase.listAllNotesForAdmin(
                session,
                searchField.getValue(),
                statusFilter.getValue()
        ));
    }

    private void openReadOnlyDetail(AdminNoteView item) {
        LectureNote note = item.note();
        Dialog dialog = new Dialog();
        dialog.setWidth("600px");
        dialog.setHeaderTitle(note.getTitle() + " — " + item.authorName());

        VerticalLayout body = new VerticalLayout();
        body.setPadding(false);
        body.add(new Paragraph("Mata Kuliah: " + note.getCourseName()
                + " | Pertemuan: " + note.getMeetingNumber()
                + " | Tanggal: " + note.getLectureDate()
                + " | Status: " + note.getStatus().getLabel()));

        Paragraph content = new Paragraph(note.getContent());
        content.getStyle().set("white-space", "pre-wrap");
        body.add(content);

        if (note.getAiSummary() != null && !note.getAiSummary().isBlank()) {
            Paragraph ai = new Paragraph("Ringkasan AI:\n" + note.getAiSummary());
            ai.getStyle().set("white-space", "pre-wrap");
            body.add(ai);
        }

        if (note.hasImageAttachment()) {
            Image img = new Image(note.getAttachmentPath(), note.getTitle());
            img.setMaxWidth("100%");
            img.setMaxHeight("320px");
            body.add(img);
        } else if (note.hasPdfAttachment()) {
            Anchor pdf = new Anchor(note.getAttachmentPath(), "Buka Lampiran PDF");
            pdf.setTarget("_blank");
            body.add(pdf);
        }

        dialog.add(body);
        dialog.getFooter().add(new Button("Tutup", e -> dialog.close()));
        dialog.open();
    }
}
