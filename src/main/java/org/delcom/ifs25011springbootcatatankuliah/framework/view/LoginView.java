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
import com.vaadin.flow.router.RouteAlias;
import org.delcom.ifs25011springbootcatatankuliah.domain.exception.DomainException;
import org.delcom.ifs25011springbootcatatankuliah.usecase.AuthSession;
import org.delcom.ifs25011springbootcatatankuliah.usecase.AuthUseCase;

@Route("login")
@RouteAlias("register")
@PageTitle("Masuk | NgeNotes")
public class LoginView extends VerticalLayout implements BeforeEnterObserver {

    private static final String LABEL_MASUK = "Masuk";
    private static final String LABEL_DAFTAR = "Daftar";
    private static final String ARIA_PRESSED = "aria-pressed";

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

        Button loginTabBtn = new Button(LABEL_MASUK);
        Button registerTabBtn = new Button(LABEL_DAFTAR);
        loginTabBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        loginTabBtn.setWidthFull();
        registerTabBtn.setWidthFull();
        loginTabBtn.getElement().setAttribute(ARIA_PRESSED, "true");
        registerTabBtn.getElement().setAttribute(ARIA_PRESSED, "false");
        registerTabBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

        Div tabs = new Div(loginTabBtn, registerTabBtn);
        tabs.getStyle().set("display", "flex").set("gap", "8px").set("width", "100%");

        VerticalLayout loginForm = buildLoginForm();
        VerticalLayout registerForm = buildRegisterForm(loginTabBtn);
        registerForm.setVisible(false);

        loginTabBtn.addClickListener(e -> switchForm(loginTabBtn, registerTabBtn, loginForm, registerForm, true));
        registerTabBtn.addClickListener(e -> switchForm(loginTabBtn, registerTabBtn, loginForm, registerForm, false));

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

        Button loginBtn = new Button(LABEL_MASUK, e -> {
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

    private VerticalLayout buildRegisterForm(Button loginTabBtn) {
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
        String target = "register".equals(path) ? LABEL_DAFTAR : LABEL_MASUK;
        // Klik tombol toggle (yang punya aria-pressed), bukan tombol submit form.
        getElement().executeJs(
                "const host=this; const target=$0; setTimeout(()=>{"
                        + "const btns=host.querySelectorAll('button[' + $1 + ']');"
                        + "for (const b of btns){ if((b.textContent||'').trim()===target){ b.click(); break; } }"
                        + "}, 50);",
                target, ARIA_PRESSED);
    }

    private static void switchForm(Button loginTabBtn, Button registerTabBtn,
                                   VerticalLayout loginForm, VerticalLayout registerForm,
                                   boolean showLogin) {
        loginForm.setVisible(showLogin);
        registerForm.setVisible(!showLogin);
        setTabState(loginTabBtn, showLogin);
        setTabState(registerTabBtn, !showLogin);
    }

    private static void setTabState(Button button, boolean active) {
        if (active) {
            button.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            button.removeThemeVariants(ButtonVariant.LUMO_TERTIARY);
        } else {
            button.removeThemeVariants(ButtonVariant.LUMO_PRIMARY);
            button.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        }
        button.getElement().setAttribute(ARIA_PRESSED, String.valueOf(active));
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
