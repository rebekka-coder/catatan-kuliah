package org.delcom.ifs25011springbootcatatankuliah;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.component.page.Inline;
import com.vaadin.flow.component.page.Push;
import com.vaadin.flow.component.page.TargetElement;
import com.vaadin.flow.server.AppShellSettings;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@Push
@StyleSheet("ngenotes.css")
public class App implements AppShellConfigurator {

    static final String META_DESCRIPTION =
            "NgeNotes: aplikasi catatan kuliah untuk menyimpan materi dari teks, PDF, gambar, "
                    + "dan transkrip YouTube, lengkap dengan asisten AI.";

    /**
     * Konten statis yang langsung tampil sebelum JavaScript Vaadin selesai dimuat.
     * Tanpa ini halaman kosong sampai bundle JS selesai, sehingga Lighthouse bisa gagal dengan NO_FCP.
     * Splash otomatis disembunyikan lewat CSS begitu view Vaadin terpasang.
     */
    static final String SPLASH_HTML =
            "<main id=\"ck-splash\" aria-live=\"polite\">"
                    + "<p class=\"ck-splash-title\">NgeNotes</p>"
                    + "<p class=\"ck-splash-sub\">Memuat aplikasi catatan kuliahâ€¦</p>"
                    + "</main>";

    static final String SPLASH_CSS =
            "#ck-splash{position:fixed;inset:0;display:flex;flex-direction:column;align-items:center;"
                    + "justify-content:center;background:#fff;color:#1f2937;font-family:system-ui,sans-serif;"
                    + "z-index:1;text-align:center;padding:1rem}"
                    + ".ck-splash-title{font-size:2rem;font-weight:700;margin:0 0 .5rem}"
                    + ".ck-splash-sub{font-size:1rem;margin:0}"
                    + "body:has(vaadin-app-layout,.ck-login) #ck-splash{display:none}";

    static final String LANG_SCRIPT = "document.documentElement.lang='id';";

    static final String A11Y_SCRIPT =
            "(function(){"
                    + "const fix=()=>{"
                    + "  document.querySelectorAll('vaadin-connection-indicator').forEach(e=>{"
                    + "    e.setAttribute('aria-hidden','true');"
                    + "  });"
                    + "  const layout=document.querySelector('vaadin-app-layout');"
                    + "  if(layout){"
                    + "    const hasMain=layout.querySelector('main,[role=\"main\"]');"
                    + "    if(!hasMain){"
                    + "      for(const k of [...layout.children]){"
                    + "        const slot=k.getAttribute('slot');"
                    + "        if(slot==='drawer'||slot==='navbar') continue;"
                    + "        if(!slot){ k.setAttribute('role','main'); k.setAttribute('id','ck-main-landmark'); break; }"
                    + "      }"
                    + "    }"
                    + "  }"
                    + "  const splash=document.getElementById('ck-splash');"
                    + "  const realMain=document.querySelector('vaadin-app-layout main, vaadin-app-layout [role=\"main\"], .ck-login main, body > main:not(#ck-splash)');"
                    + "  if(splash){"
                    + "    if(realMain){ splash.setAttribute('aria-hidden','true'); splash.setAttribute('hidden',''); }"
                    + "    else { splash.removeAttribute('aria-hidden'); splash.removeAttribute('hidden'); }"
                    + "  }"
                    + "};"
                    + "const run=()=>{fix(); setTimeout(fix,200); setTimeout(fix,1000); setTimeout(fix,2500);};"
                    + "if(document.readyState==='loading') document.addEventListener('DOMContentLoaded',run); else run();"
                    + "new MutationObserver(fix).observe(document.documentElement,{childList:true,subtree:true});"
                    + "})();";

    @Override
    public void configurePage(AppShellSettings settings) {
        settings.addFavIcon("icon", "ngenotes-icon.png", "192x192");
        settings.addMetaTag("description", META_DESCRIPTION);
        settings.addInlineWithContents(Inline.Position.PREPEND, LANG_SCRIPT, Inline.Wrapping.JAVASCRIPT);
        settings.addInlineWithContents(Inline.Position.APPEND, SPLASH_CSS, Inline.Wrapping.STYLESHEET);
        settings.addInlineWithContents(TargetElement.BODY, Inline.Position.PREPEND, SPLASH_HTML, Inline.Wrapping.NONE);
        settings.addInlineWithContents(TargetElement.BODY, Inline.Position.APPEND, A11Y_SCRIPT, Inline.Wrapping.JAVASCRIPT);
    }

    // Argumen command line sengaja tidak diteruskan (Sonar java:S4823 / Security Hotspot).
    // Konfigurasi dibaca dari environment, system property, dan file .env.
    public static void main(String[] args) {
        DotenvLoader.load();
        SpringApplication.run(App.class);
    }
}
