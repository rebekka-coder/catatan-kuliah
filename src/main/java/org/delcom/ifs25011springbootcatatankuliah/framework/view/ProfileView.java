package org.delcom.ifs25011springbootcatatankuliah.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.streams.UploadHandler;
import org.delcom.ifs25011springbootcatatankuliah.domain.exception.DomainException;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.User;
import org.delcom.ifs25011springbootcatatankuliah.usecase.AuthSession;
import org.delcom.ifs25011springbootcatatankuliah.usecase.ProfileUseCase;

import java.util.concurrent.atomic.AtomicReference;

@Route(value = "profile", layout = MainLayout.class)
@PageTitle("Profil Saya")
public class ProfileView extends VerticalLayout implements BeforeEnterObserver {

    private final ProfileUseCase profileUseCase;

    private final Avatar avatarPreview = new Avatar();
    private final TextField fullNameField = new TextField("Nama Lengkap");
    private final TextField usernameField = new TextField("Username");
    private final EmailField emailField = new EmailField("Email");
    private final Span avatarStatus = new Span();

    private final AtomicReference<byte[]> avatarBytes = new AtomicReference<>();
    private final AtomicReference<String> avatarFilename = new AtomicReference<>();
    private final AtomicReference<String> avatarContentType = new AtomicReference<>();

    public ProfileView(ProfileUseCase profileUseCase) {
        this.profileUseCase = profileUseCase;

        addClassName("ck-page");
        setPadding(true);
        setSpacing(true);
        setMaxWidth("680px");

        H2 heading = new H2("Profil Pengguna");
        avatarPreview.setWidth("72px");
        avatarPreview.setHeight("72px");

        fullNameField.setWidthFull();
        usernameField.setWidthFull();
        emailField.setWidthFull();

        Upload avatarUpload = new Upload(UploadHandler.inMemory((metadata, data) -> {
            avatarBytes.set(data);
            avatarFilename.set(metadata.fileName());
            avatarContentType.set(metadata.contentType());
            avatarStatus.setText("Foto dipilih: " + metadata.fileName());
        }));
        avatarUpload.setAcceptedFileTypes("image/png", "image/jpeg", "image/webp", "image/gif");
        avatarUpload.setMaxFiles(1);

        Button saveProfileBtn = new Button("Simpan Perubahan Profil", e -> {
            try {
                User updated = profileUseCase.updateProfile(
                        VaadinSessionContext.getCurrentSession(),
                        fullNameField.getValue(),
                        usernameField.getValue(),
                        emailField.getValue(),
                        avatarBytes.get(),
                        avatarFilename.get(),
                        avatarContentType.get()
                );
                VaadinSessionContext.refreshFromUser(updated);
                avatarBytes.set(null);
                avatarStatus.setText("");
                Notification.show("Profil berhasil diperbarui.", 3000, Notification.Position.TOP_CENTER)
                        .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                UI.getCurrent().getPage().reload();
            } catch (DomainException ex) {
                showError(ex.getMessage());
            }
        });
        saveProfileBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        H3 pwdHeading = new H3("Ubah Password");
        PasswordField currentPwd = new PasswordField("Password Saat Ini");
        currentPwd.setWidthFull();
        PasswordField newPwd = new PasswordField("Password Baru (min. 6 karakter)");
        newPwd.setWidthFull();

        Button changePwdBtn = new Button("Perbarui Password", e -> {
            try {
                profileUseCase.changePassword(
                        VaadinSessionContext.getCurrentSession(),
                        currentPwd.getValue(),
                        newPwd.getValue()
                );
                currentPwd.clear();
                newPwd.clear();
                Notification.show("Password berhasil diperbarui.", 3000, Notification.Position.TOP_CENTER)
                        .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
            } catch (DomainException ex) {
                showError(ex.getMessage());
            }
        });

        Main main = new Main(
                heading,
                avatarPreview,
                fullNameField,
                usernameField,
                emailField,
                avatarUpload,
                avatarStatus,
                saveProfileBtn,
                pwdHeading,
                currentPwd,
                newPwd,
                changePwdBtn
        );
        main.getStyle().set("display", "flex").set("flex-direction", "column").set("gap", "12px");
        add(main);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        AuthSession session = VaadinSessionContext.getCurrentSession();
        if (session == null) {
            event.forwardTo(LoginView.class);
            return;
        }
        User user = profileUseCase.getProfile(session.userId());
        avatarPreview.setName(user.getFullName());
        if (user.getAvatarPath() != null && !user.getAvatarPath().isBlank()) {
            avatarPreview.setImage(user.getAvatarPath());
        }
        fullNameField.setValue(user.getFullName());
        usernameField.setValue(user.getUsername());
        emailField.setValue(user.getEmail());
    }

    private void showError(String msg) {
        Notification.show(msg, 4000, Notification.Position.TOP_CENTER)
                .addThemeVariants(NotificationVariant.LUMO_ERROR);
    }
}
