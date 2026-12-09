package org.delcom.ifs25011springbootcatatankuliah;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.component.page.Push;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@Push
@StyleSheet("catatan-kuliah.css")
public class App implements AppShellConfigurator {

    public static void main(String[] args) {
        DotenvLoader.load();
        SpringApplication.run(App.class, args);
    }
}
