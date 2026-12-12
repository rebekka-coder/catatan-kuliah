package org.delcom.ifs25011springbootcatatankuliah.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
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
@com.vaadin.flow.router.RouteAlias("register")
@PageTitle("Masuk | NgeNotes")
public class LoginView extends VerticalLayout implements BeforeEnterObserver {

    private final AuthUseCase authUseCase;

    public LoginView(AuthUseCase authUseCase) {
        this.authUseCase = authUseCase;

        setSizeFull();
        addClassName("ck-login");
        setAlignItems(Alignment.CENTER);
        setJustifyContentMode(JustifyContentMode.CENTER);

        VerticalLayout card = new VerticalLayout();
        card.setWidth("420px");
        card.setMaxWidth("94vw");
        card.addClassName("ck-login-card");

        Image title = new Image("ngenotes-logo.png", "NgeNotes");
        title.addClassName("ck-login-logo");
        UiSupport.setIntrinsicSize(title, 480, 438);
        H1 heading = new H1("Masuk ke NgeNotes");
        heading.addClassName("ck-login-heading");
        Paragraph subtitle = new Paragraph("Tangkap materi dari PDF, gambar, dan video YouTube, lalu pahami bersama asisten AI.");
        subtitle.addClassName("ck-login-sub");

        Button loginTabBtn = new Button("Masuk");
        Button registerTabBtn = new Button("Daftar");
        loginTabBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        loginTabBtn.setWidthFull();
        registerTabBtn.setWidthFull();
        loginTabBtn.getElement().setAttribute("aria-pressed", "true");
        registerTabBtn.getElement().setAttribute("aria-pressed", "false");
        registerTabBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

        Div tabs = new Div(loginTabBtn, registerTabBtn);
        tabs.getStyle().set("display", "flex").set("gap", "8px").set("width", "100%");

        VerticalLayout loginForm = buildLoginForm();
        VerticalLayout registerForm = buildRegisterForm(loginTabBtn, registerTabBtn);
        registerForm.setVisible(false);

        loginTabBtn.addClickListener(e -> {
            loginForm.setVisible(true);
            registerForm.setVisible(false);
            loginTabBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            loginTabBtn.removeThemeVariants(ButtonVariant.LUMO_TERTIARY);
            registerTabBtn.removeThemeVariants(ButtonVariant.LUMO_PRIMARY);
            registerTabBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
            loginTabBtn.getElement().setAttribute("aria-pressed", "true");
            registerTabBtn.getElement().setAttribute("aria-pressed", "false");
        });
        registerTabBtn.addClickListener(e -> {
            loginForm.setVisible(false);
            registerForm.setVisible(true);
            registerTabBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            registerTabBtn.removeThemeVariants(ButtonVariant.LUMO_TERTIARY);
            loginTabBtn.removeThemeVariants(ButtonVariant.LUMO_PRIMARY);
            loginTabBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
            registerTabBtn.getElement().setAttribute("aria-pressed", "true");
            loginTabBtn.getElement().setAttribute("aria-pressed", "false");
        });

        card.add(title, heading, subtitle, tabs, loginForm, registerForm);
        add(new Main(card));
    }

    private VerticalLayout buildLoginForm() {
        TextField identifier = new TextField("Username atau Email");
        setNativeInputId(identifier, "login-username");
        identifier.setWidthFull();
        PasswordField password = new PasswordField("Password");
        setNativeInputId(password, "login-password");
        password.setWidthFull();

        Button loginBtn = new Button("Masuk", e -> {
            try {
                AuthSession session = authUseCase.login(identifier.getValue(), password.getValue());
                VaadinSessionContext.setCurrentSession(session);
                UI.getCurrent().navigate(DashboardView.class);
            } catch (DomainException ex) {
                showError(ex.getMessage());
            }
        });
        loginBtn.setId("login-submit");
        loginBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        loginBtn.setWidthFull();

        VerticalLayout layout = new VerticalLayout(identifier, password, loginBtn);
        layout.setPadding(false);
        return layout;
    }

    private VerticalLayout buildRegisterForm(Button loginTabBtn, Button registerTabBtn) {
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
                loginTabBtn.click();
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
            event.forwardTo(DashboardView.class);
            return;
        }
        String path = event.getLocation().getPath();
        String target = "register".equals(path) ? "Daftar" : "Masuk";
        // Klik tombol toggle (yang punya aria-pressed), bukan tombol submit form.
        getElement().executeJs(
                "const host=this; const target=$0; setTimeout(()=>{"
                        + "const btns=host.querySelectorAll('button[aria-pressed]');"
                        + "for (const b of btns){ if((b.textContent||'').trim()===target){ b.click(); break; } }"
                        + "}, 50);",
                target);
    }

    /**
     * Memasang id pada elemen {@code <input slot="input">} native di dalam komponen Vaadin, bukan pada komponen
     * luarnya, supaya penguji otomatis dapat mengisi field tersebut lewat selector #id.
     */
    private static void setNativeInputId(Component field, String id) {
        field.getElement().executeJs(
                "const host = this;"
                        + "const apply = () => {"
                        + "  const input = host.querySelector('input');"
                        + "  if (input) { input.id = $0; return true; }"
                        + "  return false;"
                        + "};"
                        + "if (!apply()) {"
                        + "  const observer = new MutationObserver(() => { if (apply()) observer.disconnect(); });"
                        + "  observer.observe(host, { childList: true });"
                        + "}",
                id);
    }

    private void showError(String message) {
        Notification.show(message, 4000, Notification.Position.TOP_CENTER)
                .addThemeVariants(NotificationVariant.LUMO_ERROR);
    }
}
