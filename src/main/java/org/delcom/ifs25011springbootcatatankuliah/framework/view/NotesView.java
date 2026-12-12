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
import com.vaadin.flow.router.RouteAlias;
import org.delcom.ifs25011springbootcatatankuliah.usecase.LectureNoteUseCase;

@Route(value = "notes", layout = MainLayout.class)
@RouteAlias(value = "catatan", layout = MainLayout.class)
@PageTitle("Semua Catatan")
public class NotesView extends Div implements BeforeEnterObserver, Refreshable {

    private final NoteListPanel panel;

    public NotesView(LectureNoteUseCase noteUseCase) {
        addClassName("ck-page");

        H1 heading = new H1("Semua Catatan");
        heading.addClassName("ck-greeting");
        Paragraph hint = new Paragraph("Cari berdasarkan kata kunci, mata kuliah, atau status belajar.");
        hint.addClassName("ck-subtitle");

        Button add = new Button("+ Catatan Baru", e -> NoteFormDialog.open(noteUseCase, null, this::refresh));
        add.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Div header = new Div(new Div(heading, hint), add);
        header.getStyle().set("display", "flex").set("justify-content", "space-between")
                .set("align-items", "center").set("flex-wrap", "wrap").set("gap", "12px");

        panel = new NoteListPanel(noteUseCase, null,
                "Tidak ada catatan yang cocok. Coba ubah filter atau tangkap catatan baru.");
        Main main = new Main(header, panel);
        main.getStyle().set("display", "flex").set("flex-direction", "column").set("gap", "18px");
        add(main);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (ViewGuards.requireUser(event)) {
            refresh();
        }
    }

    @Override
    public void refresh() {
        panel.refresh();
    }
}
