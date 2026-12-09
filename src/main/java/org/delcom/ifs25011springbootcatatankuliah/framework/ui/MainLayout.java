package org.delcom.ifs25011springbootcatatankuliah.framework.ui;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.router.AfterNavigationEvent;
import com.vaadin.flow.router.AfterNavigationObserver;
import com.vaadin.flow.router.PageTitle;
import org.delcom.ifs25011springbootcatatankuliah.usecase.AuthSession;
import org.delcom.ifs25011springbootcatatankuliah.usecase.LectureNoteUseCase;

public class MainLayout extends AppLayout implements AfterNavigationObserver {

    private final LectureNoteUseCase noteUseCase;
    private final Span viewTitle = new Span();

    public MainLayout(LectureNoteUseCase noteUseCase) {
        this.noteUseCase = noteUseCase;
        AuthSession session = VaadinSessionContext.getCurrentSession();

        setPrimarySection(Section.DRAWER);

        DrawerToggle toggle = new DrawerToggle();
        toggle.setAriaLabel("Buka atau tutup menu");
        viewTitle.addClassName("ck-navbar-title");
        addToNavbar(true, toggle, viewTitle);

        addToDrawer(buildSidebar(session));
    }

    private Div buildSidebar(AuthSession session) {
        Div sidebar = new Div();
        sidebar.addClassName("ck-sidebar");

        Div logo = new Div(VaadinIcon.BOOK.create());
        logo.addClassName("ck-brand-logo");
        Span name = new Span("Catatan Kuliah");
        name.addClassName("ck-brand-name");
        Span sub = new Span("Belajar lebih terarah");
        sub.addClassName("ck-brand-sub");
        Div brandText = new Div(name, new Div(sub));
        Div brand = new Div(logo, brandText);
        brand.addClassName("ck-brand");
        sidebar.add(brand);

        boolean isAdmin = session != null && session.isAdmin();

        if (session != null && !isAdmin) {
            Button quick = new Button("+ Tangkap Cepat", e ->
                    NoteFormDialog.open(noteUseCase, null, this::refreshContent));
            quick.addClassName("ck-quick");
            quick.setWidthFull();
            sidebar.add(quick);
        }

        SideNav nav = new SideNav();
        if (isAdmin) {
            nav.addItem(new SideNavItem("Panel Admin", AdminView.class, VaadinIcon.SHIELD.create()));
        } else {
            nav.addItem(new SideNavItem("Dashboard", DashboardView.class, VaadinIcon.DASHBOARD.create()));
            nav.addItem(new SideNavItem("Semua Catatan", NotesView.class, VaadinIcon.NOTEBOOK.create()));
            nav.addItem(new SideNavItem("Fokus Mengulang", ReviewView.class, VaadinIcon.REFRESH.create()));
            nav.addItem(new SideNavItem("Asisten AI", AiAssistantView.class, VaadinIcon.MAGIC.create()));
        }
        nav.addItem(new SideNavItem("Profil", ProfileView.class, VaadinIcon.USER.create()));
        sidebar.add(nav);

        if (session != null) {
            sidebar.add(buildUserCard(session));
        }
        return sidebar;
    }

    private Div buildUserCard(AuthSession session) {
        Avatar avatar = new Avatar(session.fullName());
        if (session.avatarPath() != null && !session.avatarPath().isBlank()) {
            avatar.setImage(session.avatarPath());
        }
        Span userName = new Span(session.fullName());
        userName.addClassName("ck-user-name");
        Span role = new Span(session.isAdmin() ? "Administrator (read-only)" : "Mahasiswa");
        role.addClassName("ck-user-role");
        Div text = new Div(userName, new Div(role));
        text.getStyle().set("flex", "1").set("min-width", "0");

        Button logout = new Button(VaadinIcon.SIGN_OUT.create(), e -> {
            VaadinSessionContext.clear();
            UI.getCurrent().navigate(LoginView.class);
        });
        logout.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        logout.setAriaLabel("Keluar");

        Div card = new Div(avatar, text, logout);
        card.addClassName("ck-user");
        return card;
    }

    private void refreshContent() {
        if (getContent() instanceof Refreshable refreshable) {
            refreshable.refresh();
        }
    }

    @Override
    public void afterNavigation(AfterNavigationEvent event) {
        Component content = getContent();
        PageTitle title = content != null ? content.getClass().getAnnotation(PageTitle.class) : null;
        viewTitle.setText(title != null ? title.value() : "");
    }
}
