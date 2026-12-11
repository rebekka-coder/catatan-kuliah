package org.delcom.ifs25011springbootcatatankuliah.framework.view;

import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/**
 * Halaman informasi publik aplikasi NgeNotes (/about).
 */
@Route("about")
@PageTitle("Tentang | NgeNotes")
public class AboutView extends VerticalLayout {

    public AboutView() {
        setSizeFull();
        addClassName("ck-login");
        setAlignItems(Alignment.CENTER);
        setJustifyContentMode(JustifyContentMode.CENTER);

        Main main = new Main();
        VerticalLayout card = new VerticalLayout();
        card.setWidth("540px");
        card.setMaxWidth("94vw");
        card.addClassName("ck-login-card");

        Image logo = new Image("ngenotes-logo.png", "Logo NgeNotes");
        logo.addClassName("ck-login-logo");
        logo.getElement().setAttribute("width", "480");
        logo.getElement().setAttribute("height", "438");

        H1 heading = new H1("Tentang NgeNotes");
        heading.addClassName("ck-greeting");

        Paragraph intro = new Paragraph(
                "NgeNotes adalah aplikasi catatan kuliah untuk menyimpan materi dari teks, PDF, gambar, "
                        + "serta transkrip YouTube, lengkap dengan pelacakan status belajar dan asisten AI."
        );
        intro.addClassName("ck-login-sub");

        H2 featuresHeading = new H2("Fitur Utama");
        Paragraph features = new Paragraph(
                "Kelola catatan per mata kuliah, tandai materi yang perlu diulang, ekstraksi teks otomatis "
                        + "dari dokumen PDF, dan buat ringkasan atau latihan soal bersama asisten AI."
        );

        Anchor loginLink = new Anchor("login", "Masuk atau Daftar Akun");
        card.add(logo, heading, intro, featuresHeading, features, loginLink);
        main.add(card);
        add(main);
    }
}
