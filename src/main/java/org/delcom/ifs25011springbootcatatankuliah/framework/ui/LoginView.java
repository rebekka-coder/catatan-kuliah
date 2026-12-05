package org.delcom.ifs25011springbootcatatankuliah.framework.ui;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25011springbootcatatankuliah.domain.exception.DomainException;
import org.delcom.ifs25011springbootcatatankuliah.usecase.AuthSession;
import org.delcom.ifs25011springbootcatatankuliah.usecase.AuthUseCase;

@Route("login")
@PageTitle("Masuk | Catatan Kuliah")
public class LoginView extends VerticalLayout implements BeforeEnterObserver {

    private final AuthUseCase authUseCase;

    public LoginView(AuthUseCase authUseCase) {
        this.authUseCase = authUseCase;

        setSizeFull();
        setAlignItems(Alignment.CENTER);
        setJustifyContentMode(JustifyContentMode.CENTER);

        VerticalLayout card = new VerticalLayout();
        card.setWidth("420px");
        card.getStyle()
                .set("border", "1px solid var(--lumo-contrast-10pct)")
                .set("border-radius", "12px")
                .set("padding", "24px")
                .set("background", "var(--lumo-base-color)")
                .set("box-shadow", "var(--lumo-box-shadow-m)");

        H1 title = new H1("Catatan Kuliah");
        title.getStyle().set("margin", "0").set("font-size", "1.6rem");
        Paragraph subtitle = new Paragraph("Kelola catatan kuliah, lampiran materi, dan ringkasan AI.");
        subtitle.getStyle().set("margin-top", "4px").set("color", "var(--lumo-secondary-text-color)");

        Tab loginTab = new Tab("Masuk");
        Tab registerTab = new Tab("Daftar");
        Tabs tabs = new Tabs(loginTab, registerTab);
        tabs.setWidthFull();

        VerticalLayout loginForm = buildLoginForm();
        VerticalLayout registerForm = buildRegisterForm(tabs, loginTab);
        registerForm.setVisible(false);

        tabs.addSelectedChangeListener(event -> {
            boolean isLogin = event.getSelectedTab() == loginTab;
            loginForm.setVisible(isLogin);
            registerForm.setVisible(!isLogin);
        });

        card.add(title, subtitle, tabs, loginForm, registerForm);
        add(card);
    }

    private VerticalLayout buildLoginForm() {
        TextField identifier = new TextField("Username atau Email");
        identifier.setWidthFull();
        PasswordField password = new PasswordField("Password");
        password.setWidthFull();

        Button loginBtn = new Button("Masuk", e -> {
            try {
                AuthSession session = authUseCase.login(identifier.getValue(), password.getValue());
                VaadinSessionContext.setCurrentSession(session);
                UI.getCurrent().navigate(NotesView.class);
            } catch (DomainException ex) {
                showError(ex.getMessage());
            }
        });
        loginBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        loginBtn.setWidthFull();

        VerticalLayout layout = new VerticalLayout(identifier, password, loginBtn);
        layout.setPadding(false);
        return layout;
    }

    private VerticalLayout buildRegisterForm(Tabs tabs, Tab loginTab) {
        TextField fullName = new TextField("Nama Lengkap");
        fullName.setWidthFull();
        TextField username = new TextField("Username");
        username.setWidthFull();
        EmailField email = new EmailField("Email");
        email.setWidthFull();
        PasswordField password = new PasswordField("Password (min. 6 karakter)");
        password.setWidthFull();

        Button registerBtn = new Button("Buat Akun", e -> {
            try {
                authUseCase.register(username.getValue(), email.getValue(), fullName.getValue(), password.getValue());
                Notification.show("Registrasi berhasil! Silakan masuk.", 3000, Notification.Position.TOP_CENTER)
                        .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                tabs.setSelectedTab(loginTab);
            } catch (DomainException ex) {
                showError(ex.getMessage());
            }
        });
        registerBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        registerBtn.setWidthFull();

        VerticalLayout layout = new VerticalLayout(fullName, username, email, password, registerBtn);
        layout.setPadding(false);
        return layout;
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (VaadinSessionContext.getCurrentSession() != null) {
            event.forwardTo(NotesView.class);
        }
    }

    private void showError(String message) {
        Notification.show(message, 4000, Notification.Position.TOP_CENTER)
                .addThemeVariants(NotificationVariant.LUMO_ERROR);
    }
}
