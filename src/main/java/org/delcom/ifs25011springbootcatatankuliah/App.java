package org.delcom.ifs25011springbootcatatankuliah;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.server.AppShellSettings;
import com.vaadin.flow.component.page.Push;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@Push
@StyleSheet("ngenotes.css")
public class App implements AppShellConfigurator {

    @Override
    public void configurePage(AppShellSettings settings) {
        settings.addFavIcon("icon", "ngenotes-icon.png", "192x192");
    }

    public static void main(String[] args) {
        DotenvLoader.load();
        SpringApplication.run(App.class, args);
    }
}
