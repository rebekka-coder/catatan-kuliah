package org.delcom.ifs25011springbootcatatankuliah.framework.view;

import com.vaadin.flow.router.BeforeEnterEvent;
import org.delcom.ifs25011springbootcatatankuliah.usecase.AuthSession;

/** Pengalihan halaman berdasarkan sesi login dan peran. */
public final class ViewGuards {

    private ViewGuards() {
    }

    /** Halaman khusus USER: tamu ke login, ADMIN ke panel admin. Mengembalikan true jika boleh melanjutkan. */
    public static boolean requireUser(BeforeEnterEvent event) {
        AuthSession session = VaadinSessionContext.getCurrentSession();
        if (session == null) {
            event.forwardTo(LoginView.class);
            return false;
        }
        if (session.isAdmin()) {
            event.forwardTo(AdminView.class);
            return false;
        }
        return true;
    }
}
