package org.delcom.ifs25011springbootcatatankuliah.framework.ui;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25011springbootcatatankuliah.usecase.AuthSession;

public class MainLayout extends AppLayout {

    public MainLayout() {
        AuthSession session = VaadinSessionContext.getCurrentSession();

        H1 logo = new H1("Catatan Kuliah");
        logo.getStyle()
                .set("font-size", "1.15rem")
                .set("margin", "0")
                .set("font-weight", "700");

        RouterLink notesLink = new RouterLink("Catatan Saya", NotesView.class);
        RouterLink profileLink = new RouterLink("Profil", ProfileView.class);

        HorizontalLayout navLinks = new HorizontalLayout(notesLink, profileLink);
        navLinks.setAlignItems(FlexComponent.Alignment.CENTER);
        navLinks.setSpacing(true);

        if (session != null && session.isAdmin()) {
            RouterLink adminLink = new RouterLink("Panel Admin", AdminView.class);
            navLinks.add(adminLink);
        }

        HorizontalLayout userSection = new HorizontalLayout();
        userSection.setAlignItems(FlexComponent.Alignment.CENTER);
        userSection.setSpacing(true);

        if (session != null) {
            Avatar avatar = new Avatar(session.fullName());
            if (session.avatarPath() != null && !session.avatarPath().isBlank()) {
                avatar.setImage(session.avatarPath());
            }
            Span userName = new Span(session.fullName() + " (" + session.role().name() + ")");
            userName.getStyle().set("font-size", "0.9rem");

            Button logoutBtn = new Button("Keluar", VaadinIcon.SIGN_OUT.create(), e -> {
                VaadinSessionContext.clear();
                UI.getCurrent().navigate(LoginView.class);
            });
            logoutBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);

            userSection.add(avatar, userName, logoutBtn);
        }

        HorizontalLayout header = new HorizontalLayout(logo, navLinks, userSection);
        header.setWidthFull();
        header.setPadding(true);
        header.setAlignItems(FlexComponent.Alignment.CENTER);
        header.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);

        addToNavbar(header);
    }
}
