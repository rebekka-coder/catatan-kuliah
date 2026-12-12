package org.delcom.ifs25011springbootcatatankuliah.framework.view;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.StudyStatus;
import org.delcom.ifs25011springbootcatatankuliah.usecase.LectureNoteUseCase;

@Route(value = "review", layout = MainLayout.class)
@PageTitle("Fokus Mengulang")
public class ReviewView extends Div implements BeforeEnterObserver, Refreshable {

    private final NoteListPanel panel;

    public ReviewView(LectureNoteUseCase noteUseCase) {
        addClassName("ck-page");

        H1 heading = new H1("Fokus Mengulang");
        heading.addClassName("ck-greeting");
        Paragraph hint = new Paragraph(
                "Catatan berstatus \"Perlu Diulang\". Ubah statusnya menjadi \"Siap Diuji\" setelah kamu paham.");
        hint.addClassName("ck-subtitle");

        panel = new NoteListPanel(noteUseCase, StudyStatus.PERLU_DIULANG,
                "Tidak ada catatan yang perlu diulang. Kerja bagus!");
        Main main = new Main(new Div(heading, hint), panel);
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
