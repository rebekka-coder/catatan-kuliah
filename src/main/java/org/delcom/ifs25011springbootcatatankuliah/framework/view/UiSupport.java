package org.delcom.ifs25011springbootcatatankuliah.framework.view;

import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import org.delcom.ifs25011springbootcatatankuliah.domain.exception.DomainException;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.concurrent.CompletionException;

/** Notifikasi, format tanggal, dan penerjemah error yang dipakai bersama oleh semua view. */
public final class UiSupport {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("id-ID")).withZone(ZoneId.systemDefault());

    private UiSupport() {
    }

    public static void success(String message) {
        Notification.show(message, 3000, Notification.Position.TOP_CENTER)
                .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }

    public static void error(String message) {
        Notification.show(message, 5000, Notification.Position.TOP_CENTER)
                .addThemeVariants(NotificationVariant.LUMO_ERROR);
    }

    /** Pesan DomainException ditampilkan apa adanya; error lain diganti pesan umum yang ramah. */
    public static String friendlyMessage(Throwable error) {
        Throwable cause = error;
        while (cause instanceof CompletionException && cause.getCause() != null) {
            cause = cause.getCause();
        }
        if (cause instanceof DomainException) {
            return cause.getMessage();
        }
        return "Terjadi kesalahan tak terduga. Silakan coba lagi beberapa saat lagi.";
    }

    /** Atribut width/height asli gambar mencegah layout shift (Lighthouse: unsized-images). */
    public static void setIntrinsicSize(Image image, int width, int height) {
        image.getElement().setAttribute("width", String.valueOf(width));
        image.getElement().setAttribute("height", String.valueOf(height));
    }

    public static String formatDate(Instant instant) {
        return instant == null ? "-" : DATE_FORMAT.format(instant);
    }
}
