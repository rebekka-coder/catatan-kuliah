package org.delcom.ifs25011springbootcatatankuliah.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.LectureNote;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.NoteStats;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.StudyStatus;
import org.delcom.ifs25011springbootcatatankuliah.usecase.AuthSession;
import org.delcom.ifs25011springbootcatatankuliah.usecase.LectureNoteUseCase;

import java.util.List;

@Route(value = "", layout = MainLayout.class)
@PageTitle("Dashboard")
public class DashboardView extends Div implements BeforeEnterObserver, Refreshable {

    private final LectureNoteUseCase noteUseCase;

    public DashboardView(LectureNoteUseCase noteUseCase) {
        this.noteUseCase = noteUseCase;
        addClassName("ck-page");
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (ViewGuards.requireUser(event)) {
            refresh();
        }
    }

    @Override
    public void refresh() {
        AuthSession session = VaadinSessionContext.getCurrentSession();
        if (session == null || session.isAdmin()) {
            return;
        }
        removeAll();

        NoteStats stats = noteUseCase.getStats(session);
        String fullName = session.fullName().trim();
        int firstSpace = fullName.indexOf(' ');
        String firstName = firstSpace < 0 ? fullName : fullName.substring(0, firstSpace);

        Main main = new Main();
        main.getStyle().set("display", "flex").set("flex-direction", "column").set("gap", "22px");

        H1 greeting = new H1("Halo, " + firstName + "!");
        greeting.addClassName("ck-greeting");
        Paragraph subtitle = new Paragraph(stats.needReview() > 0
                ? "Ada " + stats.needReview() + " catatan yang perlu kamu ulang. Yuk, lanjutkan belajar hari ini."
                : "Tangkap materi dari PDF, gambar, atau video, lalu pahami lebih cepat bersama asisten AI.");
        subtitle.addClassName("ck-subtitle");
        main.add(new Div(greeting, subtitle));

        Div statGrid = new Div(
                statCard("pink", VaadinIcon.NOTEBOOK, stats.totalNotes(), "Total Catatan"),
                statCard("peach", VaadinIcon.REFRESH, stats.needReview(), "Fokus Perlu Diulang"),
                statCard("lavender", VaadinIcon.ACADEMY_CAP, stats.courseCount(), "Jumlah Mata Kuliah"),
                statCard("yellow", VaadinIcon.FILE_TEXT_O, stats.pdfOrVideoCount(), "Materi PDF/Video"));
        statGrid.addClassName("ck-stats");
        main.add(statGrid);

        if (stats.totalNotes() == 0) {
            Paragraph text = new Paragraph("Belum ada catatan. Mulai dengan menangkap catatan pertamamu.");
            Button start = new Button("+ Tangkap Catatan Pertama",
                    e -> NoteFormDialog.open(noteUseCase, null, this::refresh));
            start.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            Image mascot = new Image("ngenotes-logo.png", "NgeNotes");
            mascot.addClassName("ck-empty-logo");
            Div empty = new Div(mascot, text, start);
            empty.addClassName("ck-empty");
            main.add(empty);
            add(main);
            return;
        }

        NoteCards.Actions actions = NoteCards.standardActions(noteUseCase, this::refresh);

        List<LectureNote> review = noteUseCase.listMyNotes(session, null, null, StudyStatus.PERLU_DIULANG);
        if (!review.isEmpty()) {
            main.add(section("Fokus Mengulang", review.stream().limit(3).toList(), actions));
        }
        List<LectureNote> recent = noteUseCase.listMyNotes(session, null, null, null);
        main.add(section("Catatan Terbaru", recent.stream().limit(6).toList(), actions));
        add(main);
    }

    private Div section(String heading, List<LectureNote> notes, NoteCards.Actions actions) {
        H2 title = new H2(heading);
        title.addClassName("ck-section-title");
        Div grid = new Div();
        grid.addClassName("ck-grid");
        notes.forEach(note -> grid.add(NoteCards.create(note, actions)));
        Div section = new Div(title, grid);
        section.getStyle().set("display", "flex").set("flex-direction", "column").set("gap", "14px");
        return section;
    }

    private Div statCard(String color, VaadinIcon icon, long value, String label) {
        Div iconBox = new Div(icon.create());
        iconBox.addClassName("ck-stat-icon");
        Span number = new Span(String.valueOf(value));
        number.addClassName("ck-stat-value");
        Span text = new Span(label);
        text.addClassName("ck-stat-label");
        Div card = new Div(iconBox, number, text);
        card.addClassNames("ck-stat", "ck-stat--" + color);
        return card;
    }
}
