package org.delcom.ifs25011springbootcatatankuliah.framework.view;

import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.LectureNote;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.StudyStatus;
import org.delcom.ifs25011springbootcatatankuliah.usecase.AuthSession;
import org.delcom.ifs25011springbootcatatankuliah.usecase.LectureNoteUseCase;

import java.util.List;

/** Pencarian + filter + grid kartu catatan. Dipakai oleh "Semua Catatan" dan "Fokus Mengulang". */
public class NoteListPanel extends Div implements Refreshable {

    private final LectureNoteUseCase useCase;
    private final StudyStatus lockedStatus;
    private final String emptyText;

    private final TextField search = new TextField();
    private final ComboBox<String> courseFilter = new ComboBox<>();
    private final ComboBox<StudyStatus> statusFilter = new ComboBox<>();
    private final Div grid = new Div();
    private boolean refreshing;

    /**
     * @param lockedStatus jika tidak null, daftar selalu dibatasi pada status ini (filter status disembunyikan)
     */
    public NoteListPanel(LectureNoteUseCase useCase, StudyStatus lockedStatus, String emptyText) {
        this.useCase = useCase;
        this.lockedStatus = lockedStatus;
        this.emptyText = emptyText;
        getStyle().set("display", "flex").set("flex-direction", "column").set("gap", "18px");

        search.setPlaceholder("Cari judul, isi, PDF, atau transkrip...");
        search.setPrefixComponent(VaadinIcon.SEARCH.create());
        search.setClearButtonVisible(true);
        search.setValueChangeMode(ValueChangeMode.LAZY);
        search.addValueChangeListener(e -> refresh());

        courseFilter.setPlaceholder("Semua mata kuliah");
        courseFilter.setClearButtonVisible(true);
        courseFilter.addValueChangeListener(e -> refresh());

        statusFilter.setPlaceholder("Semua status");
        statusFilter.setItems(StudyStatus.values());
        statusFilter.setItemLabelGenerator(StudyStatus::getLabel);
        statusFilter.setClearButtonVisible(true);
        statusFilter.addValueChangeListener(e -> refresh());
        statusFilter.setVisible(lockedStatus == null);

        Div toolbar = new Div(search, courseFilter, statusFilter);
        toolbar.addClassName("ck-toolbar");
        grid.addClassName("ck-grid");
        add(toolbar, grid);
    }

    @Override
    public void refresh() {
        if (refreshing) {
            return;
        }
        AuthSession session = VaadinSessionContext.getCurrentSession();
        if (session == null) {
            return;
        }
        refreshing = true;
        try {
            String selectedCourse = courseFilter.getValue();
            List<String> courses = useCase.listCourses(session);
            courseFilter.setItems(courses);
            courseFilter.setValue(selectedCourse != null && courses.contains(selectedCourse) ? selectedCourse : null);

            StudyStatus status = lockedStatus != null ? lockedStatus : statusFilter.getValue();
            List<LectureNote> notes = useCase.listMyNotes(session, search.getValue(), courseFilter.getValue(), status);

            grid.removeAll();
            if (notes.isEmpty()) {
                Paragraph empty = new Paragraph(emptyText);
                Div box = new Div(empty);
                box.addClassName("ck-empty");
                box.getStyle().set("grid-column", "1 / -1");
                grid.add(box);
                return;
            }
            NoteCards.Actions actions = NoteCards.standardActions(useCase, this::refresh);
            notes.forEach(note -> grid.add(NoteCards.create(note, actions)));
        } finally {
            refreshing = false;
        }
    }
}
