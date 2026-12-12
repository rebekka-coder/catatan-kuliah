package org.delcom.ifs25011springbootcatatankuliah.framework.view;

import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.ErrorParameter;
import com.vaadin.flow.router.HasErrorParameter;
import com.vaadin.flow.router.NotFoundException;
import com.vaadin.flow.router.PageTitle;
import jakarta.servlet.http.HttpServletResponse;

@PageTitle("Halaman Tidak Ditemukan | NgeNotes")
public class NotFoundView extends Main implements HasErrorParameter<NotFoundException> {

    public NotFoundView() {
        addClassName("ck-page");
        H1 heading = new H1("Halaman tidak ditemukan");
        heading.addClassName("ck-greeting");
        Paragraph message = new Paragraph("Alamat yang kamu buka tidak tersedia. Silakan kembali ke halaman utama.");
        add(heading, message);
        getStyle().set("padding", "2rem");
    }

    @Override
    public int setErrorParameter(BeforeEnterEvent event, ErrorParameter<NotFoundException> parameter) {
        return HttpServletResponse.SC_NOT_FOUND;
    }
}
