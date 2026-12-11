package org.delcom.ifs25011springbootcatatankuliah.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25011springbootcatatankuliah.domain.exception.DomainException;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.AiAssistMode;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.AiPreviewResult;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.LectureNote;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.StudyStatus;
import org.delcom.ifs25011springbootcatatankuliah.usecase.AiAssistantUseCase;
import org.delcom.ifs25011springbootcatatankuliah.usecase.AuthSession;
import org.delcom.ifs25011springbootcatatankuliah.usecase.LectureNoteUseCase;
import org.delcom.ifs25011springbootcatatankuliah.usecase.NoteInput;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Route(value = "ai", layout = MainLayout.class)
@PageTitle("Asisten AI")
public class AiAssistantView extends Div implements BeforeEnterObserver, Refreshable {

    private static final String STYLE_DISPLAY = "display";
    private static final String STYLE_FLEX_DIRECTION = "flex-direction";
    private static final String STYLE_GAP = "gap";
    private static final String FLEX = "flex";
    private static final String COLUMN = "column";

    private final LectureNoteUseCase noteUseCase;
    private final AiAssistantUseCase aiUseCase;

    private final ComboBox<LectureNote> noteBox = new ComboBox<>("1. Pilih catatan / materi");
    private final Div sourceInfo = new Div();
    private final Map<AiAssistMode, Div> modeCards = new EnumMap<>(AiAssistMode.class);
    private final Button generateBtn = new Button("Buat Pratinjau AI", VaadinIcon.MAGIC.create());
    private final ProgressBar busyBar = new ProgressBar();

    private final Div previewCard = new Div();
    private final TextField previewTitle = new TextField("Judul (bisa diedit)");
    private final TextArea previewContent = new TextArea("Hasil AI (bisa diedit sebelum disimpan)");

    private AiAssistMode selectedMode = AiAssistMode.SUMMARY_TOPICS;
    private AiPreviewResult currentPreview;
    private LectureNote currentSource;

    public AiAssistantView(LectureNoteUseCase noteUseCase, AiAssistantUseCase aiUseCase) {
        this.noteUseCase = noteUseCase;
        this.aiUseCase = aiUseCase;
        addClassName("ck-page");

        H1 heading = new H1("Asisten AI Terpandu");
        heading.addClassName("ck-greeting");
        Paragraph hint = new Paragraph(
                "Pilih materi dan mode belajar. Hasilnya muncul sebagai pratinjau yang bisa kamu edit; "
                        + "tidak ada catatan yang berubah sebelum kamu menyetujuinya.");
        hint.addClassName("ck-subtitle");

        add(new Div(heading, hint), buildControls(), buildPreview());
    }

    // ------------------------------------------------------------ tampilan

    private static void styleAsColumn(Div div, String gap) {
        div.getStyle().set(STYLE_DISPLAY, FLEX).set(STYLE_FLEX_DIRECTION, COLUMN).set(STYLE_GAP, gap);
    }

    private Div buildControls() {
        noteBox.setWidthFull();
        noteBox.setPlaceholder("Pilih catatan yang ingin dianalisis");
        noteBox.setItemLabelGenerator(n -> n.getTitle() + " — " + n.getCourseName() + " [" + n.sourceBadgeLabel() + "]");
        noteBox.setClearButtonVisible(true);
        noteBox.addValueChangeListener(e -> describeSelection(e.getValue()));

        sourceInfo.addClassName("ck-hint");

        Div sourceCard = new Div(noteBox, sourceInfo);
        sourceCard.addClassName("ck-card");
        styleAsColumn(sourceCard, "10px");

        H2 modeTitle = new H2("2. Pilih mode belajar");
        modeTitle.addClassName("ck-section-title");
        Div modes = new Div();
        modes.addClassName("ck-modes");
        for (AiAssistMode mode : AiAssistMode.values()) {
            Span name = new Span(mode.getLabel());
            name.addClassName("ck-mode-title");
            Div desc = new Div(new Span(mode.getDescription()));
            desc.addClassName("ck-mode-desc");
            Div card = new Div(name, desc);
            card.addClassName("ck-mode");
            card.addClickListener(e -> selectMode(mode));
            modeCards.put(mode, card);
            modes.add(card);
        }
        selectMode(selectedMode);

        generateBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        generateBtn.addClickListener(e -> generate());
        busyBar.setIndeterminate(true);
        busyBar.setVisible(false);

        Div left = new Div(sourceCard, modeTitle, modes, generateBtn, busyBar);
        styleAsColumn(left, "14px");
        return left;
    }

    private Div buildPreview() {
        previewTitle.setWidthFull();
        previewContent.setWidthFull();
        previewContent.setMinHeight("340px");
        previewContent.setMaxHeight("70vh");

        Button saveNew = new Button("Simpan sebagai Catatan Baru", VaadinIcon.PLUS.create(), e -> saveAsNewNote());
        saveNew.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Button append = new Button("Tambahkan ke Catatan Asli", VaadinIcon.DOWNLOAD_ALT.create(), e -> confirmAppend());
        Button discard = new Button("Buang", e -> hidePreview());
        discard.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ERROR);

        Div buttons = new Div(saveNew, append, discard);
        buttons.getStyle().set(STYLE_DISPLAY, FLEX).set(STYLE_GAP, "8px").set("flex-wrap", "wrap");

        H2 title = new H2("3. Pratinjau hasil AI");
        title.addClassName("ck-section-title");
        Paragraph note = new Paragraph(
                "\"Tambahkan ke Catatan Asli\" hanya menambah teks di bagian bawah; isi lama tidak dihapus.");
        note.addClassName("ck-hint");

        previewCard.add(title, note, previewTitle, previewContent, buttons);
        previewCard.addClassNames("ck-card", "ck-ai-preview");
        styleAsColumn(previewCard, "12px");
        previewCard.setVisible(false);
        return previewCard;
    }

    private void selectMode(AiAssistMode mode) {
        selectedMode = mode;
        modeCards.forEach((m, card) -> {
            if (m == mode) {
                card.addClassName("ck-mode--selected");
            } else {
                card.removeClassName("ck-mode--selected");
            }
        });
    }

    private void describeSelection(LectureNote note) {
        if (note == null) {
            sourceInfo.setText("");
            return;
        }
        List<String> parts = new ArrayList<>();
        if (!note.getContent().isBlank()) {
            parts.add("isi catatan (" + note.getContent().length() + " karakter)");
        }
        if (note.hasExtractedContent()) {
            parts.add((note.isYoutube() ? "transkrip video" : "teks PDF") + " (" + note.getExtractedContent().length() + " karakter)");
        }
        if (note.isImage()) {
            parts.add("gambar materi");
        }
        sourceInfo.setText(parts.isEmpty()
                ? "Catatan ini belum punya materi yang bisa dianalisis."
                : "Yang dikirim ke AI: " + String.join(", ", parts) + ".");
    }

    // --------------------------------------------------------------- aksi

    private void generate() {
        LectureNote note = noteBox.getValue();
        if (note == null) {
            UiSupport.error("Pilih catatan terlebih dahulu.");
            return;
        }
        AuthSession session = VaadinSessionContext.getCurrentSession();
        UI ui = UI.getCurrent();
        AiAssistMode mode = selectedMode;
        setBusy(true);
        CompletableFuture
                .supplyAsync(() -> aiUseCase.generateForNote(session, note.getId(), mode))
                .whenComplete((result, error) -> ui.access(() -> {
                    setBusy(false);
                    if (error != null) {
                        UiSupport.error(UiSupport.friendlyMessage(error));
                    } else {
                        showPreview(note, result);
                    }
                }));
    }

    private void setBusy(boolean busy) {
        generateBtn.setEnabled(!busy);
        generateBtn.setText(busy ? "AI sedang bekerja..." : "Buat Pratinjau AI");
        busyBar.setVisible(busy);
    }

    private void showPreview(LectureNote source, AiPreviewResult result) {
        currentSource = source;
        currentPreview = result;
        previewTitle.setValue(result.suggestedTitle());
        previewContent.setValue(result.content());
        previewCard.setVisible(true);
        previewCard.getElement().callJsFunction("scrollIntoView");
    }

    private void hidePreview() {
        currentPreview = null;
        currentSource = null;
        previewCard.setVisible(false);
        previewTitle.clear();
        previewContent.clear();
    }

    private void saveAsNewNote() {
        if (currentSource == null) {
            return;
        }
        try {
            noteUseCase.createNote(VaadinSessionContext.getCurrentSession(), NoteInput.text(
                    previewTitle.getValue(),
                    currentSource.getCourseName(),
                    currentSource.getSessionLabel(),
                    StudyStatus.BARU_DICATAT,
                    previewContent.getValue()));
            UiSupport.success("Hasil AI disimpan sebagai catatan baru.");
            hidePreview();
            refresh();
        } catch (DomainException ex) {
            UiSupport.error(ex.getMessage());
        }
    }

    private void confirmAppend() {
        if (currentPreview == null || currentSource == null) {
            return;
        }
        ConfirmDialog dialog = new ConfirmDialog();
        dialog.setHeader("Tambahkan ke catatan asli?");
        dialog.setText("Teks di kotak pratinjau akan ditambahkan di bagian bawah catatan \"" + currentSource.getTitle()
                + "\". Isi catatan yang sudah ada tidak dihapus.");
        dialog.setCancelable(true);
        dialog.setCancelText("Batal");
        dialog.setConfirmText("Ya, tambahkan");
        dialog.addConfirmListener(e -> {
            try {
                noteUseCase.appendToNote(
                        VaadinSessionContext.getCurrentSession(),
                        currentPreview.noteId(),
                        currentPreview.mode().getShortLabel() + " (AI)",
                        previewContent.getValue());
                UiSupport.success("Hasil AI ditambahkan ke catatan.");
                hidePreview();
                refresh();
            } catch (DomainException ex) {
                UiSupport.error(ex.getMessage());
            }
        });
        dialog.open();
    }

    // ------------------------------------------------------------ navigasi

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!ViewGuards.requireUser(event)) {
            return;
        }
        refresh();
        List<String> requested = event.getLocation().getQueryParameters().getParameters().get("note");
        if (requested != null && !requested.isEmpty()) {
            noteBox.getListDataView().getItems()
                    .filter(n -> String.valueOf(n.getId()).equals(requested.get(0)))
                    .findFirst()
                    .ifPresent(noteBox::setValue);
        }
    }

    @Override
    public void refresh() {
        AuthSession session = VaadinSessionContext.getCurrentSession();
        if (session == null || session.isAdmin()) {
            return;
        }
        Long selectedId = noteBox.getValue() != null ? noteBox.getValue().getId() : null;
        List<LectureNote> notes = noteUseCase.listMyNotes(session, null, null, null);
        noteBox.setItems(notes);
        if (selectedId != null) {
            notes.stream().filter(n -> n.getId().equals(selectedId)).findFirst().ifPresent(noteBox::setValue);
        }
    }
}
