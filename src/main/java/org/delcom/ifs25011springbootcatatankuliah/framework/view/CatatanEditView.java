package org.delcom.ifs25011springbootcatatankuliah.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.LectureNote;
import org.delcom.ifs25011springbootcatatankuliah.usecase.AuthSession;
import org.delcom.ifs25011springbootcatatankuliah.usecase.LectureNoteUseCase;

import java.util.List;

@Route(value = "catatan/edit", layout = MainLayout.class)
@PageTitle("Edit Catatan")
public class CatatanEditView extends Div implements BeforeEnterObserver, Refreshable {

    private final LectureNoteUseCase noteUseCase;
    private final NoteListPanel panel;
    private boolean triedOpen;

    public CatatanEditView(LectureNoteUseCase noteUseCase) {
        this.noteUseCase = noteUseCase;
        addClassName("ck-page");

        H1 heading = new H1("Edit Catatan");
        heading.addClassName("ck-greeting");
        Paragraph hint = new Paragraph("Pilih catatan yang ingin kamu ubah, lalu klik tombol Ubah.");
        hint.addClassName("ck-subtitle");

        panel = new NoteListPanel(noteUseCase, null,
                "Belum ada catatan. Buat catatan dulu dari menu Tambah Catatan.");

        Main main = new Main(new Div(heading, hint), panel);
        main.getStyle().set("display", "flex").set("flex-direction", "column").set("gap", "16px");
        add(main);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!ViewGuards.requireUser(event)) {
            return;
        }
        refresh();

        // Jika ada ?id=, buka dialog edit untuk catatan tersebut.
        List<String> ids = event.getLocation().getQueryParameters().getParameters().get("id");
        if (!triedOpen && ids != null && !ids.isEmpty()) {
            triedOpen = true;
            try {
                Long id = Long.parseLong(ids.get(0));
                AuthSession session = VaadinSessionContext.getCurrentSession();
                if (session != null) {
                    List<LectureNote> notes = noteUseCase.listMyNotes(session, null, null, null);
                    notes.stream().filter(n -> n.getId().equals(id)).findFirst()
                            .ifPresent(note -> NoteFormDialog.open(noteUseCase, note, this::refresh));
                }
            } catch (NumberFormatException ignored) {
                // abaikan id tidak valid
            }
        }
    }

    @Override
    public void refresh() {
        panel.refresh();
    }
}
