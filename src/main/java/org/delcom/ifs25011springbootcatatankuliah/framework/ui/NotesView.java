package org.delcom.ifs25011springbootcatatankuliah.framework.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import com.vaadin.flow.component.radiobutton.RadioGroupVariant;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.streams.UploadHandler;
import org.delcom.ifs25011springbootcatatankuliah.domain.exception.DomainException;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.AiAssistMode;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.AiPreviewResult;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.LectureNote;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.NoteStatus;
import org.delcom.ifs25011springbootcatatankuliah.usecase.AiAssistantUseCase;
import org.delcom.ifs25011springbootcatatankuliah.usecase.AuthSession;
import org.delcom.ifs25011springbootcatatankuliah.usecase.LectureNoteUseCase;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

@Route(value = "", layout = MainLayout.class)
@PageTitle("Catatan Kuliah Saya")
public class NotesView extends VerticalLayout implements BeforeEnterObserver {

    private final LectureNoteUseCase noteUseCase;
    private final AiAssistantUseCase aiAssistantUseCase;

    private final TextField searchField = new TextField();
    private final ComboBox<NoteStatus> statusFilter = new ComboBox<>();
    private final VerticalLayout notesContainer = new VerticalLayout();

    public NotesView(LectureNoteUseCase noteUseCase, AiAssistantUseCase aiAssistantUseCase) {
        this.noteUseCase = noteUseCase;
        this.aiAssistantUseCase = aiAssistantUseCase;

        setSizeFull();
        setPadding(true);
        setSpacing(true);

        H2 heading = new H2("Daftar Catatan Kuliah");
        heading.getStyle().set("margin", "0");

        Button addBtn = new Button("Tambah Catatan", VaadinIcon.PLUS.create(), e -> openNoteDialog(null));
        addBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Button aiBtn = new Button("Asisten AI", VaadinIcon.MAGIC.create(), e -> openAiDialog());
        aiBtn.addThemeVariants(ButtonVariant.LUMO_CONTRAST);

        HorizontalLayout actions = new HorizontalLayout(addBtn, aiBtn);

        HorizontalLayout topBar = new HorizontalLayout(heading, actions);
        topBar.setWidthFull();
        topBar.setAlignItems(FlexComponent.Alignment.CENTER);
        topBar.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);

        searchField.setPlaceholder("Cari judul, mata kuliah, atau isi...");
        searchField.setPrefixComponent(VaadinIcon.SEARCH.create());
        searchField.setClearButtonVisible(true);
        searchField.setValueChangeMode(ValueChangeMode.LAZY);
        searchField.setWidth("320px");
        searchField.addValueChangeListener(e -> refreshNotes());

        statusFilter.setPlaceholder("Semua Status");
        statusFilter.setItems(NoteStatus.values());
        statusFilter.setItemLabelGenerator(NoteStatus::getLabel);
        statusFilter.setClearButtonVisible(true);
        statusFilter.addValueChangeListener(e -> refreshNotes());

        HorizontalLayout filterBar = new HorizontalLayout(searchField, statusFilter);
        filterBar.setAlignItems(FlexComponent.Alignment.CENTER);

        notesContainer.setPadding(false);
        notesContainer.setSpacing(true);
        notesContainer.setWidthFull();

        add(topBar, filterBar, notesContainer);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (VaadinSessionContext.getCurrentSession() == null) {
            event.forwardTo(LoginView.class);
            return;
        }
        refreshNotes();
    }

    private void refreshNotes() {
        AuthSession session = VaadinSessionContext.getCurrentSession();
        if (session == null) return;

        notesContainer.removeAll();
        List<LectureNote> notes = noteUseCase.listMyNotes(
                session,
                searchField.getValue(),
                statusFilter.getValue()
        );

        if (notes.isEmpty()) {
            Paragraph empty = new Paragraph("Belum ada catatan kuliah. Klik 'Tambah Catatan' atau gunakan 'Asisten AI'.");
            empty.getStyle().set("color", "var(--lumo-secondary-text-color)");
            notesContainer.add(empty);
            return;
        }

        for (LectureNote note : notes) {
            notesContainer.add(buildNoteCard(note));
        }
    }

    private VerticalLayout buildNoteCard(LectureNote note) {
        VerticalLayout card = new VerticalLayout();
        card.setWidthFull();
        card.setPadding(true);
        card.setSpacing(false);
        card.getStyle()
                .set("border", "1px solid var(--lumo-contrast-15pct)")
                .set("border-radius", "10px")
                .set("background", "var(--lumo-base-color)");

        H3 title = new H3(note.getTitle());
        title.getStyle().set("margin", "0");

        Span badge = new Span(note.getStatus().getLabel());
        badge.getElement().getThemeList().add("badge");

        HorizontalLayout titleRow = new HorizontalLayout(title, badge);
        titleRow.setWidthFull();
        titleRow.setAlignItems(FlexComponent.Alignment.CENTER);
        titleRow.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);

        Span meta = new Span(note.getCourseName() + " • Pertemuan " + note.getMeetingNumber() + " • " + note.getLectureDate());
        meta.getStyle()
                .set("font-size", "0.85rem")
                .set("color", "var(--lumo-secondary-text-color)")
                .set("margin-bottom", "8px");

        Paragraph content = new Paragraph(note.getContent());
        content.getStyle().set("white-space", "pre-wrap").set("margin", "4px 0 8px 0");

        card.add(titleRow, meta, content);

        if (note.getAiSummary() != null && !note.getAiSummary().isBlank()) {
            Div aiBox = new Div();
            aiBox.setText("Ringkasan AI: " + note.getAiSummary());
            aiBox.getStyle()
                    .set("background", "var(--lumo-contrast-5pct)")
                    .set("padding", "8px 12px")
                    .set("border-radius", "6px")
                    .set("font-size", "0.9rem")
                    .set("margin-bottom", "8px")
                    .set("white-space", "pre-wrap");
            card.add(aiBox);
        }

        if (note.hasImageAttachment()) {
            Image thumb = new Image(note.getAttachmentPath(), "Lampiran gambar");
            thumb.setMaxHeight("180px");
            thumb.getStyle()
                    .set("border-radius", "8px")
                    .set("cursor", "zoom-in")
                    .set("margin-bottom", "8px");
            thumb.addClickListener(e -> openImageZoomDialog(note.getAttachmentPath(), note.getTitle()));
            card.add(thumb);
        } else if (note.hasPdfAttachment()) {
            Anchor pdfLink = new Anchor(note.getAttachmentPath(), "Buka Lampiran PDF");
            pdfLink.setTarget("_blank");
            pdfLink.getStyle().set("margin-bottom", "8px");
            card.add(pdfLink);
        }

        Button editBtn = new Button("Ubah", VaadinIcon.EDIT.create(), e -> openNoteDialog(note));
        editBtn.addThemeVariants(ButtonVariant.LUMO_SMALL);

        Button deleteBtn = new Button("Hapus", VaadinIcon.TRASH.create(), e -> {
            try {
                noteUseCase.deleteNote(VaadinSessionContext.getCurrentSession(), note.getId());
                showSuccess("Catatan berhasil dihapus.");
                refreshNotes();
            } catch (DomainException ex) {
                showError(ex.getMessage());
            }
        });
        deleteBtn.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_ERROR);

        HorizontalLayout footer = new HorizontalLayout(editBtn, deleteBtn);
        card.add(footer);
        return card;
    }

    private void openImageZoomDialog(String imageUrl, String title) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Pratinjau Gambar: " + title);
        Image fullImg = new Image(imageUrl, title);
        fullImg.setMaxWidth("85vw");
        fullImg.setMaxHeight("80vh");
        dialog.add(fullImg);
        Button close = new Button("Tutup", e -> dialog.close());
        dialog.getFooter().add(close);
        dialog.open();
    }

    private void openNoteDialog(LectureNote existing) {
        Dialog dialog = new Dialog();
        dialog.setWidth("620px");
        dialog.setHeaderTitle(existing == null ? "Tambah Catatan Kuliah" : "Ubah Catatan Kuliah");

        TextField titleField = new TextField("Judul Catatan");
        titleField.setWidthFull();

        TextField courseField = new TextField("Mata Kuliah");
        courseField.setWidthFull();

        IntegerField meetingField = new IntegerField("Pertemuan Ke-");
        meetingField.setMin(1);
        meetingField.setValue(1);

        DatePicker datePicker = new DatePicker("Tanggal Kuliah");
        datePicker.setValue(LocalDate.now());

        ComboBox<NoteStatus> statusBox = new ComboBox<>("Status");
        statusBox.setItems(NoteStatus.values());
        statusBox.setItemLabelGenerator(NoteStatus::getLabel);
        statusBox.setValue(NoteStatus.DRAFT);

        TextArea contentArea = new TextArea("Isi Catatan");
        contentArea.setWidthFull();
        contentArea.setMinHeight("160px");

        TextArea aiSummaryArea = new TextArea("Ringkasan AI (Opsional)");
        aiSummaryArea.setWidthFull();
        aiSummaryArea.setMinHeight("80px");

        AtomicReference<byte[]> uploadedBytes = new AtomicReference<>();
        AtomicReference<String> uploadedName = new AtomicReference<>();
        AtomicReference<String> uploadedMime = new AtomicReference<>();
        Span uploadStatus = new Span();

        Upload upload = new Upload(UploadHandler.inMemory((metadata, data) -> {
            uploadedBytes.set(data);
            uploadedName.set(metadata.fileName());
            uploadedMime.set(metadata.contentType());
            uploadStatus.setText("File dipilih: " + metadata.fileName());
        }));
        upload.setAcceptedFileTypes("image/png", "image/jpeg", "image/webp", "image/gif", "application/pdf");
        upload.setMaxFiles(1);

        Checkbox removeAttachment = new Checkbox("Hapus lampiran saat ini");
        removeAttachment.setVisible(existing != null && existing.getAttachmentPath() != null);

        if (existing != null) {
            titleField.setValue(existing.getTitle());
            courseField.setValue(existing.getCourseName());
            meetingField.setValue(existing.getMeetingNumber());
            try {
                datePicker.setValue(LocalDate.parse(existing.getLectureDate()));
            } catch (Exception ignored) {
                datePicker.setValue(LocalDate.now());
            }
            statusBox.setValue(existing.getStatus());
            contentArea.setValue(existing.getContent());
            if (existing.getAiSummary() != null) {
                aiSummaryArea.setValue(existing.getAiSummary());
            }
        }

        HorizontalLayout row = new HorizontalLayout(meetingField, datePicker, statusBox);
        row.setWidthFull();

        VerticalLayout form = new VerticalLayout(
                titleField, courseField, row, contentArea, aiSummaryArea, upload, uploadStatus, removeAttachment
        );
        form.setPadding(false);
        dialog.add(form);

        Button saveBtn = new Button("Simpan", e -> {
            try {
                AuthSession session = VaadinSessionContext.getCurrentSession();
                String dateStr = datePicker.getValue() != null ? datePicker.getValue().toString() : LocalDate.now().toString();
                int meeting = meetingField.getValue() != null ? meetingField.getValue() : 1;

                if (existing == null) {
                    noteUseCase.createNote(
                            session,
                            titleField.getValue(),
                            courseField.getValue(),
                            meeting,
                            dateStr,
                            contentArea.getValue(),
                            statusBox.getValue(),
                            aiSummaryArea.getValue(),
                            uploadedBytes.get(),
                            uploadedName.get(),
                            uploadedMime.get()
                    );
                    showSuccess("Catatan berhasil ditambahkan.");
                } else {
                    noteUseCase.updateNote(
                            session,
                            existing.getId(),
                            titleField.getValue(),
                            courseField.getValue(),
                            meeting,
                            dateStr,
                            contentArea.getValue(),
                            statusBox.getValue(),
                            aiSummaryArea.getValue(),
                            uploadedBytes.get(),
                            uploadedName.get(),
                            uploadedMime.get(),
                            removeAttachment.getValue()
                    );
                    showSuccess("Catatan berhasil diperbarui.");
                }
                dialog.close();
                refreshNotes();
            } catch (DomainException ex) {
                showError(ex.getMessage());
            }
        });
        saveBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Button cancelBtn = new Button("Batal", e -> dialog.close());
        dialog.getFooter().add(cancelBtn, saveBtn);
        dialog.open();
    }

    private void openAiDialog() {
        AuthSession session = VaadinSessionContext.getCurrentSession();
        if (session == null) {
            showError("Silakan login terlebih dahulu.");
            return;
        }

        Dialog dialog = new Dialog();
        dialog.setWidth("720px");
        dialog.setHeaderTitle("Asisten AI Catatan Kuliah");

        List<LectureNote> existingNotes = noteUseCase.listMyNotes(session, null, null);
        ComboBox<LectureNote> existingNoteBox = new ComboBox<>("Isi Cepat dari Catatan yang Ada (Opsional)");
        existingNoteBox.setWidthFull();
        existingNoteBox.setItems(existingNotes);
        existingNoteBox.setItemLabelGenerator(n -> n.getTitle() + " (" + n.getCourseName() + ")");
        existingNoteBox.setClearButtonVisible(true);
        existingNoteBox.setPlaceholder("Pilih catatan untuk dianalisis, atau ketik manual di bawah...");

        TextField courseField = new TextField("Mata Kuliah");
        courseField.setWidthFull();
        courseField.setPlaceholder("Contoh: Pemrograman Berorientasi Objek");

        RadioButtonGroup<AiAssistMode> modeGroup = new RadioButtonGroup<>("Mode Asisten AI");
        modeGroup.addThemeVariants(RadioGroupVariant.LUMO_VERTICAL);
        modeGroup.setItems(AiAssistMode.values());
        modeGroup.setItemLabelGenerator(AiAssistMode::getLabel);
        modeGroup.setValue(AiAssistMode.SUMMARY_KEY_POINTS);
        modeGroup.setWidthFull();

        TextArea inputArea = new TextArea("Teks Materi / Topik");
        inputArea.setWidthFull();
        inputArea.setMinHeight("120px");
        inputArea.setPlaceholder("Tempel catatan mentah atau topik perkuliahan di sini...");

        existingNoteBox.addValueChangeListener(ev -> {
            LectureNote selected = ev.getValue();
            if (selected != null) {
                courseField.setValue(selected.getCourseName());
                inputArea.setValue(selected.getTitle() + "\n\n" + selected.getContent());
            }
        });

        AtomicReference<byte[]> pdfBytes = new AtomicReference<>();
        Span pdfStatus = new Span();

        Upload pdfUpload = new Upload(UploadHandler.inMemory((metadata, data) -> {
            pdfBytes.set(data);
            pdfStatus.setText("PDF dipilih: " + metadata.fileName());
        }));
        pdfUpload.setAcceptedFileTypes("application/pdf");
        pdfUpload.setMaxFiles(1);

        TextField previewTitle = new TextField("Judul Hasil AI (dapat diedit)");
        previewTitle.setWidthFull();
        TextArea previewContent = new TextArea("Isi Catatan / Penjelasan AI (dapat diedit)");
        previewContent.setWidthFull();
        previewContent.setMinHeight("150px");
        TextArea previewSummary = new TextArea("Ringkasan / Poin Evaluasi / Gap (dapat diedit)");
        previewSummary.setWidthFull();
        previewSummary.setMinHeight("110px");

        VerticalLayout previewSection = new VerticalLayout(previewTitle, previewContent, previewSummary);
        previewSection.setPadding(false);
        previewSection.setVisible(false);

        Button saveToDbBtn = new Button("Simpan sebagai Catatan Baru", e -> {
            try {
                noteUseCase.createNote(
                        VaadinSessionContext.getCurrentSession(),
                        previewTitle.getValue(),
                        courseField.getValue() == null || courseField.getValue().isBlank() ? "Umum" : courseField.getValue(),
                        1,
                        LocalDate.now().toString(),
                        previewContent.getValue(),
                        NoteStatus.DRAFT,
                        previewSummary.getValue(),
                        null,
                        null,
                        null
                );
                showSuccess("Hasil AI berhasil disimpan sebagai catatan baru.");
                dialog.close();
                refreshNotes();
            } catch (DomainException ex) {
                showError(ex.getMessage());
            }
        });
        saveToDbBtn.addThemeVariants(ButtonVariant.LUMO_SUCCESS, ButtonVariant.LUMO_PRIMARY);
        saveToDbBtn.setVisible(false);

        Button updateSelectedBtn = new Button("Perbarui Catatan Terpilih", e -> {
            LectureNote selected = existingNoteBox.getValue();
            if (selected == null) {
                showError("Pilih catatan terlebih dahulu untuk diperbarui.");
                return;
            }
            try {
                noteUseCase.updateNote(
                        VaadinSessionContext.getCurrentSession(),
                        selected.getId(),
                        previewTitle.getValue(),
                        courseField.getValue() == null || courseField.getValue().isBlank() ? selected.getCourseName() : courseField.getValue(),
                        selected.getMeetingNumber(),
                        selected.getLectureDate(),
                        previewContent.getValue(),
                        selected.getStatus(),
                        previewSummary.getValue(),
                        null,
                        null,
                        null,
                        false
                );
                showSuccess("Catatan terpilih berhasil diperbarui dengan hasil AI.");
                dialog.close();
                refreshNotes();
            } catch (DomainException ex) {
                showError(ex.getMessage());
            }
        });
        updateSelectedBtn.addThemeVariants(ButtonVariant.LUMO_CONTRAST);
        updateSelectedBtn.setVisible(false);

        Button generateBtn = new Button("Buat Pratinjau AI", VaadinIcon.MAGIC.create(), e -> {
            try {
                AiPreviewResult result = aiAssistantUseCase.generatePreview(
                        VaadinSessionContext.getCurrentSession(),
                        courseField.getValue(),
                        inputArea.getValue(),
                        pdfBytes.get(),
                        modeGroup.getValue()
                );
                previewTitle.setValue(result.suggestedTitle());
                previewContent.setValue(result.structuredContent());
                String summaryAndCards = result.summary()
                        + (result.flashcards().isBlank() ? "" : "\n\nPoin Tambahan / Latihan:\n" + result.flashcards());
                previewSummary.setValue(summaryAndCards.trim());
                previewSection.setVisible(true);
                saveToDbBtn.setVisible(true);
                updateSelectedBtn.setVisible(existingNoteBox.getValue() != null);
            } catch (DomainException ex) {
                showError(ex.getMessage());
            } catch (Exception ex) {
                showError("Gagal memproses permintaan AI. Periksa koneksi atau konfigurasi API key.");
            }
        });
        generateBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        VerticalLayout content = new VerticalLayout(
                existingNoteBox, courseField, modeGroup, inputArea, pdfUpload, pdfStatus, generateBtn, previewSection
        );
        content.setPadding(false);
        dialog.add(content);

        Button closeBtn = new Button("Tutup", e -> dialog.close());
        dialog.getFooter().add(closeBtn, updateSelectedBtn, saveToDbBtn);
        dialog.open();
    }

    private void showSuccess(String msg) {
        Notification.show(msg, 3000, Notification.Position.TOP_CENTER)
                .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }

    private void showError(String msg) {
        Notification.show(msg, 4000, Notification.Position.TOP_CENTER)
                .addThemeVariants(NotificationVariant.LUMO_ERROR);
    }
}
