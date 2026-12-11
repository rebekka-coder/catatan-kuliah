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

        // ---- identitas & konteks belajar
        TextField title = new TextField("Judul catatan");
        title.setWidthFull();
        title.setMaxLength(255);

        List<String> courses = new ArrayList<>(useCase.listCourses(session));
        if (existing != null && courses.stream().noneMatch(c -> c.equalsIgnoreCase(existing.getCourseName()))) {
            courses.add(existing.getCourseName());
        }
        ComboBox<String> course = new ComboBox<>("Mata kuliah / topik");
        course.setItems(courses);
        course.setAllowCustomValue(true);
        course.addCustomValueSetListener(e -> course.setValue(e.getDetail()));
        course.setHelperText("Pilih yang ada, atau ketik nama baru lalu tekan Enter.");
        course.setWidthFull();

        TextField sessionLabel = new TextField("Sesi");
        sessionLabel.setPlaceholder("Pertemuan 4 / Praktikum 2");
        sessionLabel.setMaxLength(100);

        ComboBox<StudyStatus> status = new ComboBox<>("Status belajar");
        status.setItems(StudyStatus.values());
        status.setItemLabelGenerator(StudyStatus::getLabel);
        status.setAllowCustomValue(false);
        status.setValue(StudyStatus.BARU_DICATAT);

        HorizontalLayout row = new HorizontalLayout(sessionLabel, status);
        row.setWidthFull();
        row.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.START);
        sessionLabel.setWidth("50%");
        status.setWidth("50%");

        TextArea content = new TextArea("Isi catatan / ringkasan");
        content.setWidthFull();
        content.setMinHeight("150px");
        content.setHelperText("Wajib diisi jika tidak melampirkan PDF, gambar, atau video.");

        // ---- sumber materi
        RadioButtonGroup<SourceType> sourceType = new RadioButtonGroup<>("Sumber materi");
        sourceType.setItems(SourceType.values());
        sourceType.setItemLabelGenerator(type -> switch (type) {
            case NONE -> "Hanya teks";
            case PDF -> "Dokumen PDF";
            case IMAGE -> "Gambar JPG/PNG";
            case YOUTUBE -> "URL YouTube";
        });
        sourceType.setValue(existing != null ? existing.getSourceType() : SourceType.NONE);

        AtomicReference<byte[]> fileBytes = new AtomicReference<>();
        AtomicReference<String> fileName = new AtomicReference<>();
        AtomicReference<String> fileMime = new AtomicReference<>();
        AtomicReference<SourceType> fileKind = new AtomicReference<>();

        Span pdfStatus = new Span(existing != null && existing.isPdf()
                ? "PDF saat ini dipertahankan kecuali Anda mengunggah yang baru." : "");
        Upload pdfUpload = new Upload(UploadHandler.inMemory((metadata, data) -> {
            fileBytes.set(data);
            fileName.set(metadata.fileName());
            fileMime.set(metadata.contentType());
            fileKind.set(SourceType.PDF);
            pdfStatus.setText("PDF dipilih: " + metadata.fileName() + ". Teksnya diekstrak saat disimpan.");
        }));
        pdfUpload.setAcceptedFileTypes("application/pdf", ".pdf");
        pdfUpload.setMaxFiles(1);
        pdfUpload.setMaxFileSize(MAX_UPLOAD_BYTES);
        Div pdfBox = new Div(pdfUpload, pdfStatus);

        Span imageStatus = new Span(existing != null && existing.isImage()
                ? "Gambar saat ini dipertahankan kecuali Anda mengunggah yang baru." : "");
        Upload imageUpload = new Upload(UploadHandler.inMemory((metadata, data) -> {
            fileBytes.set(data);
            fileName.set(metadata.fileName());
            fileMime.set(metadata.contentType());
            fileKind.set(SourceType.IMAGE);
            imageStatus.setText("Gambar dipilih: " + metadata.fileName());
        }));
        imageUpload.setAcceptedFileTypes("image/png", "image/jpeg", ".png", ".jpg", ".jpeg");
        imageUpload.setMaxFiles(1);
        imageUpload.setMaxFileSize(MAX_UPLOAD_BYTES);
        Div imageBox = new Div(imageUpload, imageStatus);

        TextField youtubeUrl = new TextField("URL YouTube");
        youtubeUrl.setPlaceholder("https://www.youtube.com/watch?v=...");
        youtubeUrl.setWidthFull();
        if (existing != null && existing.isYoutube()) {
            youtubeUrl.setValue(existing.getSourcePathOrUrl());
        }
        Button fetchTranscript = new Button("Ambil transkrip otomatis", VaadinIcon.DOWNLOAD.create());
        Paragraph youtubeHint = new Paragraph(
                "Jika video tidak punya subtitle atau pengambilan gagal, tempel transkrip secara manual pada kolom di bawah.");
        youtubeHint.addClassName("ck-hint");
        VerticalLayout youtubeBox = new VerticalLayout(youtubeUrl, fetchTranscript, youtubeHint);
        youtubeBox.setPadding(false);

        TextArea extracted = new TextArea();
        extracted.setWidthFull();
        extracted.setMinHeight("140px");

        if (existing != null) {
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

        Runnable updateVisibility = () -> {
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
        };
        sourceType.addValueChangeListener(e -> {
            SourceType type = e.getValue();
            boolean sameAsSaved = existing != null && existing.getSourceType() == type && existing.hasExtractedContent();
            extracted.setValue(sameAsSaved ? existing.getExtractedContent() : "");
            updateVisibility.run();
        });
        updateVisibility.run();

        fetchTranscript.addClickListener(e -> {
            UI ui = UI.getCurrent();
            String url = youtubeUrl.getValue();
            fetchTranscript.setEnabled(false);
            fetchTranscript.setText("Mengambil transkrip...");
            CompletableFuture
                    .supplyAsync(() -> useCase.fetchYoutubeTranscript(session, url))
                    .whenComplete((transcript, error) -> ui.access(() -> {
                        fetchTranscript.setEnabled(true);
                        fetchTranscript.setText("Ambil transkrip otomatis");
                        if (error != null) {
                            UiSupport.error(UiSupport.friendlyMessage(error));
                            extracted.focus();
                        } else {
                            extracted.setValue(transcript);
                            UiSupport.success("Transkrip berhasil diambil. Anda masih bisa mengeditnya.");
                        }
                    }));
        });

        VerticalLayout form = new VerticalLayout(
                title, course, row, content, sourceType, pdfBox, imageBox, youtubeBox, extracted);
        form.setPadding(false);
        dialog.add(form);

        Button save = new Button("Simpan", e -> {
            try {
                SourceType type = sourceType.getValue() != null ? sourceType.getValue() : SourceType.NONE;
                byte[] bytes = fileKind.get() == type ? fileBytes.get() : null;
                NoteInput base = NoteInput.text(
                        title.getValue(), course.getValue(), sessionLabel.getValue(), status.getValue(), content.getValue());
                NoteInput input = switch (type) {
                    case NONE -> base;
                    case PDF -> bytes != null
                            ? base.withFile(type, bytes, fileName.get(), fileMime.get())
                            : base.keepingSource(type, existing != null && existing.isPdf() ? extracted.getValue() : null);
                    case IMAGE -> bytes != null
                            ? base.withFile(type, bytes, fileName.get(), fileMime.get())
                            : base.keepingSource(type, null);
                    case YOUTUBE -> base.withYoutube(youtubeUrl.getValue(), extracted.getValue());
                };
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
        });
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dialog.getFooter().add(new Button("Batal", e -> dialog.close()), save);
        dialog.open();
    }
}
