package org.delcom.ifs25011springbootcatatankuliah.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.IFrame;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.LectureNote;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.YoutubeLinks;

/** Detail catatan: isi, pemutar video embed, gambar dengan zoom, tautan PDF, dan teks ekstraksi/transkrip. */
public final class NoteDetailDialog {

    private NoteDetailDialog() {
    }

    /**
     * @param authorLabel nama penulis (untuk tampilan admin), boleh null
     * @param readOnly    true untuk admin: tombol aksi tidak ditampilkan
     * @param onAskAi     aksi tombol "Kirim ke Asisten AI", boleh null
     */
    public static void open(LectureNote note, String authorLabel, boolean readOnly, Runnable onAskAi) {
        Dialog dialog = new Dialog();
        dialog.setWidth("780px");
        dialog.setHeaderTitle(note.getTitle());

        VerticalLayout body = new VerticalLayout();
        body.setPadding(false);
        body.setSpacing(true);

        Div badges = new Div(NoteCards.sourceBadge(note), NoteCards.statusBadge(note.getStudyStatus()));
        badges.addClassName("ck-badges");
        String meta = NoteCards.metaLine(note) + (authorLabel != null ? " • oleh " + authorLabel : "");
        Span metaLine = new Span(meta);
        metaLine.addClassName("ck-note-meta");
        body.add(badges, metaLine);

        if (!note.getContent().isBlank()) {
            Paragraph content = new Paragraph(note.getContent());
            content.addClassName("ck-detail-text");
            body.add(content);
        }

        addSource(body, note);

        if (note.hasExtractedContent()) {
            Div extracted = new Div();
            extracted.setText(note.getExtractedContent());
            extracted.addClassName("ck-extracted");
            String summary = note.isYoutube() ? "Transkrip video" : "Teks hasil ekstraksi PDF";
            Details details = new Details(summary + " (" + note.getExtractedContent().length() + " karakter)", extracted);
            details.setWidthFull();
            body.add(details);
        }

        dialog.add(body);

        Button close = new Button("Tutup", e -> dialog.close());
        dialog.getFooter().add(close);
        if (!readOnly && onAskAi != null) {
            Button ask = new Button("Kirim ke Asisten AI", VaadinIcon.MAGIC.create(), e -> {
                dialog.close();
                onAskAi.run();
            });
            ask.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            dialog.getFooter().add(ask);
        }
        dialog.open();
    }

    private static void addSource(VerticalLayout body, LectureNote note) {
        switch (note.getSourceType()) {
            case IMAGE -> {
                Image image = new Image(note.getSourcePathOrUrl(), "Gambar materi: " + note.getTitle());
                image.setMaxWidth("100%");
                image.setMaxHeight("380px");
                image.getStyle().set("border-radius", "12px").set("cursor", "zoom-in");
                image.addClickListener(e -> ImageLightbox.open(note.getSourcePathOrUrl(), note.getTitle()));
                Button zoom = new Button("Perbesar gambar", VaadinIcon.EXPAND_FULL.create(),
                        e -> ImageLightbox.open(note.getSourcePathOrUrl(), note.getTitle()));
                zoom.addThemeVariants(ButtonVariant.LUMO_SMALL);
                body.add(image, zoom);
            }
            case YOUTUBE -> note.youtubeVideoId().ifPresent(id -> {
                IFrame frame = new IFrame(YoutubeLinks.embedUrl(id));
                frame.addClassName("ck-video-frame");
                frame.getElement().setAttribute("title", note.getTitle());
                frame.getElement().setAttribute("allow",
                        "accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share");
                frame.getElement().setAttribute("allowfullscreen", true);
                frame.getElement().setAttribute("referrerpolicy", "strict-origin-when-cross-origin");
                Anchor open = new Anchor(note.getSourcePathOrUrl(), "Buka di YouTube");
                open.setTarget("_blank");
                body.add(frame, open);
            });
            case PDF -> {
                Anchor link = new Anchor(note.getSourcePathOrUrl(), "Buka dokumen PDF di tab baru");
                link.setTarget("_blank");
                Div chip = new Div(VaadinIcon.FILE_TEXT_O.create(), link);
                chip.addClassName("ck-pdf-chip");
                body.add(chip);
            }
            default -> {
                // hanya teks
            }
        }
    }
}
