package com.elderlyphone.app.util;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.Set;

public class PreferencesManager {
    private static final String PREFS_NAME = "elderly_phone_prefs";
    private static final String KEY_SELECTED_CONTACTS = "selected_contacts";

    private final SharedPreferences prefs;

    public PreferencesManager(Context context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void saveSelectedContacts(Set<String> contactIds) {
        prefs.edit().putStringSet(KEY_SELECTED_CONTACTS, new HashSet<>(contactIds)).apply();
    }

    public Set<String> getSelectedContacts() {
        return new HashSet<>(prefs.getStringSet(KEY_SELECTED_CONTACTS, new HashSet<>()));
    }
}
