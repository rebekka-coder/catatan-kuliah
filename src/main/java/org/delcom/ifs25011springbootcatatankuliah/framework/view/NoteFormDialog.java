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

    private NoteFormDialog() {
    }

    public static void open(LectureNoteUseCase useCase, LectureNote existing, Runnable onSaved) {
        AuthSession session = VaadinSessionContext.getCurrentSession();
        if (session == null) {
            UiSupport.error("Silakan login terlebih dahulu.");
            return;
        }

        Dialog dialog = new Dialog();
        dialog.setWidth("720px");
        dialog.setHeaderTitle(existing == null ? "Tangkap Catatan Baru" : "Ubah Catatan");

        NoteForm form = new NoteForm(useCase, session, existing);
        dialog.add(form.layout());

        Button save = new Button("Simpan", e -> form.save(dialog, onSaved));
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dialog.getFooter().add(new Button("Batal", e -> dialog.close()), save);
        dialog.open();
    }

    /** Menyusun komponen formulir dan menyimpan keadaan unggahan untuk satu dialog. */
    private static final class NoteForm {

        private final LectureNoteUseCase useCase;
        private final AuthSession session;
        private final LectureNote existing;

        private final TextField title = new TextField("Judul catatan");
        private final ComboBox<String> course = new ComboBox<>("Mata kuliah / topik");
        private final TextField sessionLabel = new TextField("Sesi");
        private final ComboBox<StudyStatus> status = new ComboBox<>("Status belajar");
        private final TextArea content = new TextArea("Isi catatan / ringkasan");
        private final RadioButtonGroup<SourceType> sourceType = new RadioButtonGroup<>("Sumber materi");
        private final TextField youtubeUrl = new TextField("URL YouTube");
        private final Button fetchTranscript = new Button("Ambil transkrip otomatis", VaadinIcon.DOWNLOAD.create());
        private final TextArea extracted = new TextArea();

        private final AtomicReference<byte[]> fileBytes = new AtomicReference<>();
        private final AtomicReference<String> fileName = new AtomicReference<>();
        private final AtomicReference<String> fileMime = new AtomicReference<>();
        private final AtomicReference<SourceType> fileKind = new AtomicReference<>();

        private final Div pdfBox;
        private final Div imageBox;
        private final VerticalLayout youtubeBox;
        private final VerticalLayout layout;

        NoteForm(LectureNoteUseCase useCase, AuthSession session, LectureNote existing) {
            this.useCase = useCase;
            this.session = session;
            this.existing = existing;

            // ---- identitas & konteks belajar
            title.setWidthFull();
            title.setMaxLength(255);
            configureCourse();
            sessionLabel.setPlaceholder("Pertemuan 4 / Praktikum 2");
            sessionLabel.setMaxLength(100);
            configureStatus();

            HorizontalLayout row = new HorizontalLayout(sessionLabel, status);
            row.setWidthFull();
            row.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.START);
            sessionLabel.setWidth("50%");
            status.setWidth("50%");

            content.setWidthFull();
            content.setMinHeight("150px");
            content.setHelperText("Wajib diisi jika tidak melampirkan PDF, gambar, atau video.");

            // ---- sumber materi
            configureSourceType();
            pdfBox = uploadBox(SourceType.PDF,
                    existing != null && existing.isPdf()
                            ? "PDF saat ini dipertahankan kecuali Anda mengunggah yang baru." : "",
                    name -> "PDF dipilih: " + name + ". Teksnya diekstrak saat disimpan.",
                    "application/pdf", ".pdf");
            imageBox = uploadBox(SourceType.IMAGE,
                    existing != null && existing.isImage()
                            ? "Gambar saat ini dipertahankan kecuali Anda mengunggah yang baru." : "",
                    name -> "Gambar dipilih: " + name,
                    "image/png", "image/jpeg", ".png", ".jpg", ".jpeg");
            youtubeBox = buildYoutubeBox();

            extracted.setWidthFull();
            extracted.setMinHeight("140px");

            prefillFromExisting();
            wireVisibility();
            fetchTranscript.addClickListener(e -> startTranscriptFetch());

            layout = new VerticalLayout(
                    title, course, row, content, sourceType, pdfBox, imageBox, youtubeBox, extracted);
            layout.setPadding(false);
        }

        VerticalLayout layout() {
            return layout;
        }

        private void configureCourse() {
            List<String> courses = new ArrayList<>(useCase.listCourses(session));
            if (existing != null && courses.stream().noneMatch(c -> c.equalsIgnoreCase(existing.getCourseName()))) {
                courses.add(existing.getCourseName());
            }
            course.setItems(courses);
            course.setAllowCustomValue(true);
            course.addCustomValueSetListener(e -> course.setValue(e.getDetail()));
            course.setHelperText("Pilih yang ada, atau ketik nama baru lalu tekan Enter.");
            course.setWidthFull();
        }

        private void configureStatus() {
            status.setItems(StudyStatus.values());
            status.setItemLabelGenerator(StudyStatus::getLabel);
            status.setAllowCustomValue(false);
            status.setValue(StudyStatus.BARU_DICATAT);
        }

        private void configureSourceType() {
            sourceType.setItems(SourceType.values());
            sourceType.setItemLabelGenerator(type -> switch (type) {
                case NONE -> "Hanya teks";
                case PDF -> "Dokumen PDF";
                case IMAGE -> "Gambar JPG/PNG";
                case YOUTUBE -> "URL YouTube";
            });
            sourceType.setValue(existing != null ? existing.getSourceType() : SourceType.NONE);
        }

        private Div uploadBox(SourceType kind, String initialStatus, UnaryOperator<String> selectedMessage,
                              String... acceptedTypes) {
            Span statusLabel = new Span(initialStatus);
            Upload upload = new Upload(UploadHandler.inMemory((metadata, data) -> {
                fileBytes.set(data);
                fileName.set(metadata.fileName());
                fileMime.set(metadata.contentType());
                fileKind.set(kind);
                statusLabel.setText(selectedMessage.apply(metadata.fileName()));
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
            Paragraph youtubeHint = new Paragraph(
                    "Jika video tidak punya subtitle atau pengambilan gagal, tempel transkrip secara manual pada kolom di bawah.");
            youtubeHint.addClassName("ck-hint");
            VerticalLayout box = new VerticalLayout(youtubeUrl, fetchTranscript, youtubeHint);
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

        private void wireVisibility() {
            sourceType.addValueChangeListener(e -> {
                SourceType type = e.getValue();
                boolean sameAsSaved = existing != null && existing.getSourceType() == type && existing.hasExtractedContent();
                extracted.setValue(sameAsSaved ? existing.getExtractedContent() : "");
                updateVisibility();
            });
            updateVisibility();
        }

        private void updateVisibility() {
            SourceType type = sourceType.getValue();
            pdfBox.setVisible(type == SourceType.PDF);
            imageBox.setVisible(type == SourceType.IMAGE);
            youtubeBox.setVisible(type == SourceType.YOUTUBE);
            boolean editsExtracted = type == SourceType.YOUTUBE
                    || (type == SourceType.PDF && existing != null && existing.isPdf());
            extracted.setVisible(editsExtracted);
            extracted.setLabel(type == SourceType.YOUTUBE
                    ? "Transkrip video (bisa diedit atau ditempel manual)"
                    : "Teks hasil ekstraksi PDF (bisa diedit)");
        }

        private void startTranscriptFetch() {
            UI ui = UI.getCurrent();
            String url = youtubeUrl.getValue();
            fetchTranscript.setEnabled(false);
            fetchTranscript.setText("Mengambil transkrip...");
            CompletableFuture
                    .supplyAsync(() -> useCase.fetchYoutubeTranscript(session, url))
                    .whenComplete((transcript, error) -> ui.access(() -> onTranscriptFetched(transcript, error)));
        }

        private void onTranscriptFetched(String transcript, Throwable error) {
            fetchTranscript.setEnabled(true);
            fetchTranscript.setText("Ambil transkrip otomatis");
            if (error != null) {
                UiSupport.error(UiSupport.friendlyMessage(error));
                extracted.focus();
            } else {
                extracted.setValue(transcript);
                UiSupport.success("Transkrip berhasil diambil. Anda masih bisa mengeditnya.");
            }
        }

        void save(Dialog dialog, Runnable onSaved) {
            try {
                NoteInput input = buildInput();
                if (existing == null) {
                    useCase.createNote(session, input);
                    UiSupport.success("Catatan berhasil disimpan.");
                } else {
                    useCase.updateNote(session, existing.getId(), input);
                    UiSupport.success("Catatan berhasil diperbarui.");
                }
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
                case PDF -> bytes != null
                        ? base.withFile(type, bytes, fileName.get(), fileMime.get())
                        : base.keepingSource(type, keptPdfText());
                case IMAGE -> bytes != null
                        ? base.withFile(type, bytes, fileName.get(), fileMime.get())
                        : base.keepingSource(type, null);
                case YOUTUBE -> base.withYoutube(youtubeUrl.getValue(), extracted.getValue());
            };
        }

        private String keptPdfText() {
            return existing != null && existing.isPdf() ? extracted.getValue() : null;
        }
    }
}
