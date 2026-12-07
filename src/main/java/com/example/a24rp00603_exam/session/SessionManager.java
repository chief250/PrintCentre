package com.example.a24rp00603_exam.session;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.a24rp00603_exam.model.User;

public class SessionManager {
    private static final String PREF_NAME = "print_centre_session";
    private static final String KEY_TOKEN = "token";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_FULL_NAME = "full_name";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_ROLE = "role";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void saveSession(String token, User user) {
        prefs.edit()
                .putString(KEY_TOKEN, token)
                .putInt(KEY_USER_ID, user.getUserId())
                .putString(KEY_FULL_NAME, user.getFullName())
                .putString(KEY_USERNAME, user.getUsername())
                .putString(KEY_ROLE, user.getRole())
                .apply();
    }

    public boolean isLoggedIn() {
        String token = getToken();
        return token != null && !token.isEmpty() && prefs.getInt(KEY_USER_ID, 0) > 0;
    }

    public String getToken() {
        return prefs.getString(KEY_TOKEN, null);
    }

    public User getCurrentUser() {
        if (!isLoggedIn()) {
            return null;
        }
        return new User(
                prefs.getInt(KEY_USER_ID, 0),
                prefs.getString(KEY_FULL_NAME, ""),
                prefs.getString(KEY_USERNAME, ""),
                prefs.getString(KEY_ROLE, "")
        );
    }

    public void clearSession() {
        prefs.edit().clear().apply();
    }
}
