package org.delcom.ifs25011springbootcatatankuliah;

import com.vaadin.flow.server.AppShellSettings;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.boot.SpringApplication;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.*;

class AppTest {

    @Test
    void configuresAppShellAndStartsSpringAfterLoadingDotenv() {
        App app = new App();
        assertNotNull(app);
        AppShellSettings settings = mock(AppShellSettings.class);
        app.configurePage(settings);
        verify(settings).addFavIcon("icon", "ngenotes-icon.png", "192x192");

        try (MockedStatic<DotenvLoader> dotenv = mockStatic(DotenvLoader.class);
             MockedStatic<SpringApplication> spring = mockStatic(SpringApplication.class)) {
            spring.when(() -> SpringApplication.run(App.class, new String[]{"test"})).thenReturn(null);
            App.main(new String[]{"test"});
            dotenv.verify(DotenvLoader::load);
            spring.verify(() -> SpringApplication.run(App.class, new String[]{"test"}));
        }
    }
}
