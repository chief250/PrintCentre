package com.example.a24rp00603_exam;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.a24rp00603_exam.network.ApiClient;
import com.example.a24rp00603_exam.session.SessionManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class MainActivity extends AppCompatActivity {

    private TextInputLayout tilUsername;
    private TextInputLayout tilPassword;
    private TextInputEditText etUsername;
    private TextInputEditText etPassword;
    private TextView tvLoginError;
    private MaterialButton btnLogin;
    private ProgressBar progressLogin;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sessionManager = new SessionManager(this);

        if (sessionManager.isLoggedIn()) {
            navigateToDashboard();
            return;
        }

        setContentView(R.layout.activity_main);

        tilUsername = findViewById(R.id.tilUsername);
        tilPassword = findViewById(R.id.tilPassword);
        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        tvLoginError = findViewById(R.id.tvLoginError);
        btnLogin = findViewById(R.id.btnLogin);
        progressLogin = findViewById(R.id.progressLogin);

        TextView tvApiHostNote = findViewById(R.id.tvApiHostNote);
        tvApiHostNote.setText("API Server: " + ApiClient.getBaseUrl());

        btnLogin.setOnClickListener(v -> attemptLogin());
        etPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin();
                return true;
            }
            return false;
        });
    }

    private void attemptLogin() {
        tilUsername.setError(null);
        tilPassword.setError(null);
        tvLoginError.setVisibility(View.GONE);

        String username = etUsername.getText() != null ? etUsername.getText().toString().trim() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString() : "";

        boolean valid = true;
        if (username.isEmpty()) {
            tilUsername.setError("Please enter your username");
            valid = false;
        }
        if (password.isEmpty()) {
            tilPassword.setError("Please enter your password");
            valid = false;
        }
        if (!valid) {
            return;
        }

        setLoading(true);
        ApiClient.login(username, password, new ApiClient.ApiCallback<>() {
            @Override
            public void onSuccess(ApiClient.LoginResult result) {
                setLoading(false);
                sessionManager.saveSession(result.token, result.user);
                Toast.makeText(
                        MainActivity.this,
                        "Welcome, " + result.user.getFullName(),
                        Toast.LENGTH_SHORT
                ).show();
                navigateToDashboard();
            }

            @Override
            public void onError(String message) {
                setLoading(false);
                tvLoginError.setText(message);
                tvLoginError.setVisibility(View.VISIBLE);
            }
        });
    }

    private void setLoading(boolean loading) {
        btnLogin.setEnabled(!loading);
        progressLogin.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private void navigateToDashboard() {
        Intent intent = new Intent(this, DashboardActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
