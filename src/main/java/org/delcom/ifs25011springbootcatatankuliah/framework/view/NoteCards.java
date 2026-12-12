package org.delcom.ifs25011springbootcatatankuliah.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.router.QueryParameters;
import org.delcom.ifs25011springbootcatatankuliah.domain.exception.DomainException;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.LectureNote;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.StudyStatus;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.YoutubeLinks;
import org.delcom.ifs25011springbootcatatankuliah.usecase.LectureNoteUseCase;

import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/** Kartu catatan, badge, dan aksi standar (detail, ubah, hapus, kirim ke AI) yang dipakai banyak halaman. */
public final class NoteCards {

    private NoteCards() {
    }

    public record Actions(
            Consumer<LectureNote> open,
            Consumer<LectureNote> edit,
            Consumer<LectureNote> delete,
            Consumer<LectureNote> askAi
    ) {
    }

    /** Aksi standar untuk pemilik catatan; onChanged dipanggil setelah data berubah. */
    public static Actions standardActions(LectureNoteUseCase useCase, Runnable onChanged) {
        return new Actions(
                note -> NoteDetailDialog.open(note, null, false, () -> sendToAi(note)),
                note -> NoteFormDialog.open(useCase, note, onChanged),
                note -> confirmDelete(useCase, note, onChanged),
                NoteCards::sendToAi
        );
    }

    public static void sendToAi(LectureNote note) {
        UI.getCurrent().navigate("ai", QueryParameters.simple(Map.of("note", String.valueOf(note.getId()))));
    }

    private static void confirmDelete(LectureNoteUseCase useCase, LectureNote note, Runnable onChanged) {
        ConfirmDialog dialog = new ConfirmDialog();
        dialog.setHeader("Hapus catatan?");
        dialog.setText("Catatan \"" + note.getTitle() + "\" beserta file lampirannya akan dihapus permanen.");
        dialog.setCancelable(true);
        dialog.setCancelText("Batal");
        dialog.setConfirmText("Hapus");
        dialog.setConfirmButtonTheme("error primary");
        dialog.addConfirmListener(e -> {
            try {
                useCase.deleteNote(VaadinSessionContext.getCurrentSession(), note.getId());
                UiSupport.success("Catatan berhasil dihapus.");
                onChanged.run();
            } catch (DomainException ex) {
                UiSupport.error(ex.getMessage());
            }
        });
        dialog.open();
    }

    // ------------------------------------------------------------- badge

    public static Span sourceBadge(LectureNote note) {
        Span badge = new Span(note.sourceBadgeLabel());
        badge.addClassNames("ck-badge", "ck-badge--" + note.getSourceType().name().toLowerCase(Locale.ROOT));
        return badge;
    }

    public static Span statusBadge(StudyStatus status) {
        Span badge = new Span(status.getLabel());
        badge.addClassNames("ck-badge", "ck-badge--" + status.name().toLowerCase(Locale.ROOT));
        return badge;
    }

    public static String metaLine(LectureNote note) {
        StringBuilder sb = new StringBuilder(note.getCourseName());
        if (note.getSessionLabel() != null && !note.getSessionLabel().isBlank()) {
            sb.append(" • ").append(note.getSessionLabel());
        }
        return sb.append(" • ").append(UiSupport.formatDate(note.getCreatedAt())).toString();
    }

    // -------------------------------------------------------------- kartu

    public static Div create(LectureNote note, Actions actions) {
        Div card = new Div();
        card.addClassNames("ck-card", "ck-note", "ck-note--" + note.getSourceType().name().toLowerCase(Locale.ROOT));

        Div badges = new Div(sourceBadge(note), statusBadge(note.getStudyStatus()));
        badges.addClassName("ck-badges");

        H3 title = new H3(note.getTitle());
        title.addClassName("ck-note-title");
        if (actions != null) {
            title.addClickListener(e -> actions.open().accept(note));
        }

        Span meta = new Span(metaLine(note));
        meta.addClassName("ck-note-meta");

        card.add(badges, title, meta);

        String snippet = snippetOf(note);
        if (!snippet.isBlank()) {
            Paragraph text = new Paragraph(snippet.length() > 260 ? snippet.substring(0, 260) + "…" : snippet);
            text.addClassName("ck-note-snippet");
            card.add(text);
        }

        addSourcePreview(card, note, actions);

        if (actions != null) {
            card.add(buildActionRow(note, actions));
        }
        return card;
    }

    private static String snippetOf(LectureNote note) {
        if (!note.getContent().isBlank()) {
            return note.getContent();
        }
        return note.hasExtractedContent() ? note.getExtractedContent() : "";
    }

    private static void addSourcePreview(Div card, LectureNote note, Actions actions) {
        switch (note.getSourceType()) {
            case IMAGE -> {
                Image thumb = new Image(note.getSourcePathOrUrl(), "Gambar materi: " + note.getTitle());
                Div wrap = new Div(thumb);
                wrap.addClassName("ck-thumb");
                wrap.getElement().setAttribute("title", "Klik untuk memperbesar");
                wrap.addClickListener(e -> ImageLightbox.open(note.getSourcePathOrUrl(), note.getTitle()));
                card.add(wrap);
            }
            case YOUTUBE -> note.youtubeVideoId().ifPresent(id -> {
                Image thumb = new Image(YoutubeLinks.thumbnailUrl(id), "Video: " + note.getTitle());
                Span play = new Span("▶");
                play.addClassName("ck-play");
                Div wrap = new Div(thumb, play);
                wrap.addClassNames("ck-thumb", "ck-thumb--video");
                if (actions != null) {
                    wrap.addClickListener(e -> actions.open().accept(note));
                }
                card.add(wrap);
            });
            case PDF -> {
                Anchor link = new Anchor(note.getSourcePathOrUrl(), "Buka dokumen PDF");
                link.setTarget("_blank");
                Div chip = new Div(VaadinIcon.FILE_TEXT_O.create(), link);
                chip.addClassName("ck-pdf-chip");
                card.add(chip);
            }
            default -> {
                // catatan teks saja: tidak ada pratinjau sumber
            }
        }
    }

    private static Div buildActionRow(LectureNote note, Actions actions) {
        Button detail = new Button("Detail", VaadinIcon.EYE.create(), e -> actions.open().accept(note));
        detail.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);

        Button ai = new Button("Tanya AI", VaadinIcon.MAGIC.create(), e -> actions.askAi().accept(note));
        ai.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SMALL);

        Button edit = new Button(VaadinIcon.EDIT.create(), e -> actions.edit().accept(note));
        edit.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
        edit.setAriaLabel("Ubah catatan");

        Button delete = new Button(VaadinIcon.TRASH.create(), e -> actions.delete().accept(note));
        delete.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_ERROR);
        delete.setAriaLabel("Hapus catatan");

        Div row = new Div(detail, ai, edit, delete);
        row.addClassName("ck-note-actions");
        return row;
    }
}
