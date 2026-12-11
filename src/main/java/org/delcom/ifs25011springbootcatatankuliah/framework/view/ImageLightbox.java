package org.delcom.ifs25011springbootcatatankuliah.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.icon.VaadinIcon;

/** Modal zoom untuk membaca diagram atau foto papan tulis dengan jelas. */
public final class ImageLightbox {

    private static final int MIN_ZOOM = 50;
    private static final int MAX_ZOOM = 400;
    private static final int STEP = 25;

    private ImageLightbox() {
    }

    public static void open(String imageUrl, String title) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(title);

        Image image = new Image(imageUrl, title);
        image.setWidth("100%");
        Div body = new Div(image);
        body.addClassName("ck-lightbox-body");

        int[] zoom = {100};
        Button zoomOut = new Button(VaadinIcon.MINUS.create(), e -> {
            zoom[0] = Math.max(MIN_ZOOM, zoom[0] - STEP);
            image.setWidth(zoom[0] + "%");
        });
        zoomOut.setAriaLabel("Perkecil");
        Button zoomIn = new Button(VaadinIcon.PLUS.create(), e -> {
            zoom[0] = Math.min(MAX_ZOOM, zoom[0] + STEP);
            image.setWidth(zoom[0] + "%");
        });
        zoomIn.setAriaLabel("Perbesar");
        Button reset = new Button("Pas layar", e -> {
            zoom[0] = 100;
            image.setWidth("100%");
        });
        reset.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

        Anchor openTab = new Anchor(imageUrl, "Buka di tab baru");
        openTab.setTarget("_blank");

        Button close = new Button("Tutup", e -> dialog.close());
        close.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        dialog.add(body);
        dialog.getFooter().add(zoomOut, zoomIn, reset, openTab, close);
        dialog.open();
    }
}
