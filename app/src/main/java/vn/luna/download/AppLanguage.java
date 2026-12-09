package vn.luna.download;

import android.content.Context;
import android.content.res.Configuration;
import android.os.LocaleList;

import java.util.Locale;

enum AppLanguage {
    VIETNAMESE("vi", "🇻🇳 VI", "🇻🇳 Tiếng Việt"),
    ENGLISH("en", "🇬🇧 EN", "🇬🇧 English");

    private final String code;
    final String badge;
    final String title;

    AppLanguage(String code, String badge, String title) {
        this.code = code;
        this.badge = badge;
        this.title = title;
    }

    static AppLanguage current(Context context) {
        String code = context.getSharedPreferences("luna_settings", Context.MODE_PRIVATE)
                .getString("language", VIETNAMESE.code);
        return ENGLISH.code.equals(code) ? ENGLISH : VIETNAMESE;
    }

    void select(Context context) {
        context.getSharedPreferences("luna_settings", Context.MODE_PRIVATE).edit().putString("language", code).apply();
    }

    static Context localize(Context context) {
        AppLanguage language = current(context);
        Configuration current = context.getResources().getConfiguration();
        LocaleList locales = current.getLocales();
        if (locales.size() == 1 && language.code.equals(locales.get(0).getLanguage())) return context;
        Configuration configuration = new Configuration(current);
        configuration.setLocales(new LocaleList(Locale.forLanguageTag(language.code)));
        return context.createConfigurationContext(configuration);
    }
}
