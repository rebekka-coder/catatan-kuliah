package org.delcom.ifs25011springbootcatatankuliah.framework.view;

import com.vaadin.flow.server.VaadinSession;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.User;
import org.delcom.ifs25011springbootcatatankuliah.usecase.AuthSession;

public final class VaadinSessionContext {

    private static final String SESSION_KEY = AuthSession.class.getName();

    private VaadinSessionContext() {
    }

    public static AuthSession getCurrentSession() {
        VaadinSession session = VaadinSession.getCurrent();
        if (session == null) {
            return null;
        }
        return (AuthSession) session.getAttribute(SESSION_KEY);
    }

    public static void setCurrentSession(AuthSession authSession) {
        VaadinSession session = VaadinSession.getCurrent();
        if (session != null) {
            session.setAttribute(SESSION_KEY, authSession);
        }
    }

    public static void refreshFromUser(User user) {
        setCurrentSession(AuthSession.fromUser(user));
    }

    public static void clear() {
        VaadinSession session = VaadinSession.getCurrent();
        if (session != null) {
            session.setAttribute(SESSION_KEY, null);
            session.close();
        }
    }
}
