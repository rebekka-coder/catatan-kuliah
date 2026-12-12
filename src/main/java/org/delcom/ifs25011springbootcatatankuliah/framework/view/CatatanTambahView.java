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
import org.delcom.ifs25011springbootcatatankuliah.usecase.LectureNoteUseCase;

@Route(value = "catatan/tambah", layout = MainLayout.class)
@PageTitle("Tambah Catatan")
public class CatatanTambahView extends Div implements BeforeEnterObserver {

    private final LectureNoteUseCase noteUseCase;
    private boolean opened;

    public CatatanTambahView(LectureNoteUseCase noteUseCase) {
        this.noteUseCase = noteUseCase;
        addClassName("ck-page");

        H1 heading = new H1("Tambah Catatan");
        heading.addClassName("ck-greeting");
        Paragraph hint = new Paragraph("Buat catatan baru dari teks, PDF, gambar, atau video YouTube.");
        hint.addClassName("ck-subtitle");

        Button open = new Button("Buka Form Catatan", e -> openForm());
        open.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Main main = new Main(new Div(heading, hint), open);
        main.getStyle().set("display", "flex").set("flex-direction", "column").set("gap", "16px");
        add(main);
    }

    private void openForm() {
        NoteFormDialog.open(noteUseCase, null, () -> getUI().ifPresent(ui -> ui.navigate(NotesView.class)));
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!ViewGuards.requireUser(event)) {
            return;
        }
        if (!opened) {
            opened = true;
            event.getUI().access(this::openForm);
        }
    }
}
