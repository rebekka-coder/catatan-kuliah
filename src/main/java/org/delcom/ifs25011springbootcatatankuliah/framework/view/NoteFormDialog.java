package org.delcom.ifs25011springbootcatatankuliah.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.server.streams.UploadHandler;
import org.delcom.ifs25011springbootcatatankuliah.domain.exception.DomainException;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.LectureNote;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.SourceType;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.StudyStatus;
import org.delcom.ifs25011springbootcatatankuliah.usecase.AuthSession;
import org.delcom.ifs25011springbootcatatankuliah.usecase.LectureNoteUseCase;
import org.delcom.ifs25011springbootcatatankuliah.usecase.NoteInput;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.UnaryOperator;

/** Form tambah/ubah catatan, juga dipakai tombol "+ Tangkap Cepat" di sidebar. */
public final class NoteFormDialog {

    private static final int MAX_UPLOAD_BYTES = 10 * 1024 * 1024;
    private static final String FETCH_LABEL = "Ambil transkrip otomatis";

    private NoteFormDialog() {
    }

    public static void open(LectureNoteUseCase useCase, LectureNote existing, Runnable onSaved) {
        AuthSession session = VaadinSessionContext.getCurrentSession();
        if (session == null) {
            UiSupport.error("Silakan login terlebih dahulu.");
            return;
        }
        new NoteForm(useCase, session, existing, onSaved).show();
    }

    /** Satu instance mewakili satu dialog yang sedang terbuka. */
    private static final class NoteForm {

        private final LectureNoteUseCase useCase;
        private final AuthSession session;
        private final LectureNote existing;
        private final Runnable onSaved;

        private final Dialog dialog = new Dialog();
        private final TextField title = new TextField("Judul catatan");
        private final ComboBox<String> course = new ComboBox<>("Mata kuliah / topik");
        private final TextField sessionLabel = new TextField("Sesi");
        private final ComboBox<StudyStatus> status = new ComboBox<>("Status belajar");
        private final TextArea content = new TextArea("Isi catatan / ringkasan");
        private final RadioButtonGroup<SourceType> sourceType = new RadioButtonGroup<>("Sumber materi");
        private final TextArea extracted = new TextArea();
        private final TextField youtubeUrl = new TextField("URL YouTube");
        private final Button fetchTranscript = new Button(FETCH_LABEL, VaadinIcon.DOWNLOAD.create());

        private final AtomicReference<byte[]> fileBytes = new AtomicReference<>();
        private final AtomicReference<String> fileName = new AtomicReference<>();
        private final AtomicReference<String> fileMime = new AtomicReference<>();
        private final AtomicReference<SourceType> fileKind = new AtomicReference<>();

        private final Div pdfBox;
        private final Div imageBox;
        private final VerticalLayout youtubeBox;

        NoteForm(LectureNoteUseCase useCase, AuthSession session, LectureNote existing, Runnable onSaved) {
            this.useCase = useCase;
            this.session = session;
            this.existing = existing;
            this.onSaved = onSaved;

            configureIdentityFields();
            configureSourceSelector();
            this.pdfBox = buildUploadBox(SourceType.PDF, isExistingPdf(),
                    "PDF saat ini dipertahankan kecuali Anda mengunggah yang baru.",
                    name -> "PDF dipilih: " + name + ". Teksnya diekstrak saat disimpan.",
                    "application/pdf", ".pdf");
            this.imageBox = buildUploadBox(SourceType.IMAGE, existing != null && existing.isImage(),
                    "Gambar saat ini dipertahankan kecuali Anda mengunggah yang baru.",
                    name -> "Gambar dipilih: " + name,
                    "image/png", "image/jpeg", ".png", ".jpg", ".jpeg");
            this.youtubeBox = buildYoutubeBox();
            extracted.setWidthFull();
            extracted.setMinHeight("140px");

            prefillFromExisting();
            sourceType.addValueChangeListener(e -> onSourceTypeChanged(e.getValue()));
            updateVisibility();
            fetchTranscript.addClickListener(e -> fetchTranscriptAsync());
        }

        void show() {
            dialog.setWidth("720px");
            dialog.setHeaderTitle(existing == null ? "Tangkap Catatan Baru" : "Ubah Catatan");

            VerticalLayout form = new VerticalLayout(
                    title, course, buildSessionRow(), content, sourceType, pdfBox, imageBox, youtubeBox, extracted);
            form.setPadding(false);
            dialog.add(form);

            Button save = new Button("Simpan", e -> save());
            save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            dialog.getFooter().add(new Button("Batal", e -> dialog.close()), save);
            dialog.open();
        }

        // ------------------------------------------------------------ membangun komponen

        private boolean isExistingPdf() {
            return existing != null && existing.isPdf();
        }

        private void configureIdentityFields() {
            title.setWidthFull();
            title.setMaxLength(255);

            List<String> courses = new ArrayList<>(useCase.listCourses(session));
            if (existing != null && courses.stream().noneMatch(c -> c.equalsIgnoreCase(existing.getCourseName()))) {
                courses.add(existing.getCourseName());
            }
            course.setItems(courses);
            course.setAllowCustomValue(true);
            course.addCustomValueSetListener(e -> course.setValue(e.getDetail()));
            course.setHelperText("Pilih yang ada, atau ketik nama baru lalu tekan Enter.");
            course.setWidthFull();

            sessionLabel.setPlaceholder("Pertemuan 4 / Praktikum 2");
            sessionLabel.setMaxLength(100);

            status.setItems(StudyStatus.values());
            status.setItemLabelGenerator(StudyStatus::getLabel);
            status.setAllowCustomValue(false);
            status.setValue(StudyStatus.BARU_DICATAT);

            content.setWidthFull();
            content.setMinHeight("150px");
            content.setHelperText("Wajib diisi jika tidak melampirkan PDF, gambar, atau video.");
        }

        private HorizontalLayout buildSessionRow() {
            HorizontalLayout row = new HorizontalLayout(sessionLabel, status);
            row.setWidthFull();
            row.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.START);
            sessionLabel.setWidth("50%");
            status.setWidth("50%");
            return row;
        }

        private void configureSourceSelector() {
            sourceType.setItems(SourceType.values());
            sourceType.setItemLabelGenerator(type -> switch (type) {
                case NONE -> "Hanya teks";
                case PDF -> "Dokumen PDF";
                case IMAGE -> "Gambar JPG/PNG";
                case YOUTUBE -> "URL YouTube";
            });
            sourceType.setValue(existing != null ? existing.getSourceType() : SourceType.NONE);
        }

        private Div buildUploadBox(
                SourceType kind,
                boolean hasExistingOfKind,
                String keptMessage,
                UnaryOperator<String> chosenMessage,
                String... acceptedTypes
        ) {
            Span statusLabel = new Span(hasExistingOfKind ? keptMessage : "");
            Upload upload = new Upload(UploadHandler.inMemory((metadata, data) -> {
                fileBytes.set(data);
                fileName.set(metadata.fileName());
                fileMime.set(metadata.contentType());
                fileKind.set(kind);
                statusLabel.setText(chosenMessage.apply(metadata.fileName()));
            }));
            upload.setAcceptedFileTypes(acceptedTypes);
            upload.setMaxFiles(1);
            upload.setMaxFileSize(MAX_UPLOAD_BYTES);
            return new Div(upload, statusLabel);
        }

        private VerticalLayout buildYoutubeBox() {
            youtubeUrl.setPlaceholder("https://www.youtube.com/watch?v=...");
            youtubeUrl.setWidthFull();
            if (existing != null && existing.isYoutube()) {
                youtubeUrl.setValue(existing.getSourcePathOrUrl());
            }
            Paragraph hint = new Paragraph(
                    "Jika video tidak punya subtitle atau pengambilan gagal, tempel transkrip secara manual pada kolom di bawah.");
            hint.addClassName("ck-hint");
            VerticalLayout box = new VerticalLayout(youtubeUrl, fetchTranscript, hint);
            box.setPadding(false);
            return box;
        }

        private void prefillFromExisting() {
            if (existing == null) {
                return;
            }
            title.setValue(existing.getTitle());
            course.setValue(existing.getCourseName());
            if (existing.getSessionLabel() != null) {
                sessionLabel.setValue(existing.getSessionLabel());
            }
            status.setValue(existing.getStudyStatus());
            content.setValue(existing.getContent());
            if (existing.hasExtractedContent()) {
                extracted.setValue(existing.getExtractedContent());
            }
        }

        // ------------------------------------------------------------ perilaku

        private void updateVisibility() {
            SourceType type = sourceType.getValue();
            pdfBox.setVisible(type == SourceType.PDF);
            imageBox.setVisible(type == SourceType.IMAGE);
            youtubeBox.setVisible(type == SourceType.YOUTUBE);
            boolean editsExtracted = type == SourceType.YOUTUBE || (type == SourceType.PDF && isExistingPdf());
            extracted.setVisible(editsExtracted);
            extracted.setLabel(type == SourceType.YOUTUBE
                    ? "Transkrip video (bisa diedit atau ditempel manual)"
                    : "Teks hasil ekstraksi PDF (bisa diedit)");
        }

        private void onSourceTypeChanged(SourceType type) {
            boolean sameAsSaved = existing != null && existing.getSourceType() == type && existing.hasExtractedContent();
            extracted.setValue(sameAsSaved ? existing.getExtractedContent() : "");
            updateVisibility();
        }

        private void fetchTranscriptAsync() {
            UI ui = UI.getCurrent();
            String url = youtubeUrl.getValue();
            fetchTranscript.setEnabled(false);
            fetchTranscript.setText("Mengambil transkrip...");
            CompletableFuture
                    .supplyAsync(() -> useCase.fetchYoutubeTranscript(session, url))
                    .whenComplete((transcript, error) -> ui.access(() -> onTranscriptResult(transcript, error)));
        }

        private void onTranscriptResult(String transcript, Throwable error) {
            fetchTranscript.setEnabled(true);
            fetchTranscript.setText(FETCH_LABEL);
            if (error != null) {
                UiSupport.error(UiSupport.friendlyMessage(error));
                extracted.focus();
            } else {
                extracted.setValue(transcript);
                UiSupport.success("Transkrip berhasil diambil. Anda masih bisa mengeditnya.");
            }
        }

        // ------------------------------------------------------------ simpan

        private void save() {
            try {
                persist(buildInput());
                dialog.close();
                if (onSaved != null) {
                    onSaved.run();
                }
            } catch (DomainException ex) {
                UiSupport.error(ex.getMessage());
            }
        }

        private NoteInput buildInput() {
            SourceType type = sourceType.getValue() != null ? sourceType.getValue() : SourceType.NONE;
            byte[] bytes = fileKind.get() == type ? fileBytes.get() : null;
            NoteInput base = NoteInput.text(
                    title.getValue(), course.getValue(), sessionLabel.getValue(), status.getValue(), content.getValue());
            return switch (type) {
                case NONE -> base;
                case PDF -> withFileOrKeep(base, type, bytes, isExistingPdf() ? extracted.getValue() : null);
                case IMAGE -> withFileOrKeep(base, type, bytes, null);
                case YOUTUBE -> base.withYoutube(youtubeUrl.getValue(), extracted.getValue());
            };
        }

        private NoteInput withFileOrKeep(NoteInput base, SourceType type, byte[] bytes, String keptExtracted) {
            if (bytes != null) {
                return base.withFile(type, bytes, fileName.get(), fileMime.get());
            }
            return base.keepingSource(type, keptExtracted);
        }

        private void persist(NoteInput input) {
            if (existing == null) {
                useCase.createNote(session, input);
                UiSupport.success("Catatan berhasil disimpan.");
            } else {
                useCase.updateNote(session, existing.getId(), input);
                UiSupport.success("Catatan berhasil diperbarui.");
            }
        }
    }
}
