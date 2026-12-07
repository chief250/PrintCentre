package com.example.a24rp00603_exam;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.a24rp00603_exam.model.User;
import com.example.a24rp00603_exam.network.ApiClient;
import com.example.a24rp00603_exam.session.SessionManager;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class RegisterRequesterActivity extends AppCompatActivity {

    private TextInputLayout tilFullName;
    private TextInputLayout tilUsername;
    private TextInputLayout tilPassword;
    private TextInputLayout tilConfirmPassword;
    private TextInputEditText etFullName;
    private TextInputEditText etUsername;
    private TextInputEditText etPassword;
    private TextInputEditText etConfirmPassword;
    private TextView tvRegMessage;
    private MaterialButton btnRegister;
    private ProgressBar progressRegister;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sessionManager = new SessionManager(this);
        User currentUser = sessionManager.getCurrentUser();
        if (currentUser == null || !currentUser.isPrintOperator()) {
            Toast.makeText(this, "Only print operators can register staff requesters.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        setContentView(R.layout.activity_register_requester);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        tilFullName = findViewById(R.id.tilRegFullName);
        tilUsername = findViewById(R.id.tilRegUsername);
        tilPassword = findViewById(R.id.tilRegPassword);
        tilConfirmPassword = findViewById(R.id.tilRegConfirmPassword);
        etFullName = findViewById(R.id.etRegFullName);
        etUsername = findViewById(R.id.etRegUsername);
        etPassword = findViewById(R.id.etRegPassword);
        etConfirmPassword = findViewById(R.id.etRegConfirmPassword);
        tvRegMessage = findViewById(R.id.tvRegMessage);
        btnRegister = findViewById(R.id.btnRegisterRequester);
        progressRegister = findViewById(R.id.progressRegister);

        btnRegister.setOnClickListener(v -> submitRegistration());
    }

    private void submitRegistration() {
        tilFullName.setError(null);
        tilUsername.setError(null);
        tilPassword.setError(null);
        tilConfirmPassword.setError(null);
        tvRegMessage.setVisibility(View.GONE);

        String fullName = etFullName.getText() != null ? etFullName.getText().toString().trim() : "";
        String username = etUsername.getText() != null ? etUsername.getText().toString().trim() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString() : "";
        String confirm = etConfirmPassword.getText() != null ? etConfirmPassword.getText().toString() : "";

        boolean valid = true;
        if (fullName.isEmpty()) {
            tilFullName.setError("Full name is required");
            valid = false;
        }
        if (username.length() < 3 || !username.matches("[A-Za-z0-9_.-]+")) {
            tilUsername.setError("Use 3+ letters, numbers, _, ., or -");
            valid = false;
        }
        if (password.length() < 6) {
            tilPassword.setError("Password must be at least 6 characters");
            valid = false;
        }
        if (!password.equals(confirm)) {
            tilConfirmPassword.setError("Passwords do not match");
            valid = false;
        }

        if (!valid) {
            return;
        }

        setLoading(true);
        ApiClient.registerRequester(
                sessionManager.getToken(),
                fullName,
                username,
                password,
                new ApiClient.ApiCallback<>() {
                    @Override
                    public void onSuccess(User created) {
                        setLoading(false);
                        showBanner(
                                "Staff requester \"" + created.getFullName() + "\" (@"
                                        + created.getUsername() + ") registered successfully.",
                                false
                        );
                        etFullName.setText("");
                        etUsername.setText("");
                        etPassword.setText("");
                        etConfirmPassword.setText("");
                    }

                    @Override
                    public void onError(String message) {
                        setLoading(false);
                        showBanner(message, true);
                    }
                }
        );
    }

    private void showBanner(String message, boolean isError) {
        tvRegMessage.setText(message);
        tvRegMessage.setBackgroundColor(ContextCompat.getColor(
                this,
                isError ? R.color.status_cancelled_bg : R.color.status_ready_bg
        ));
        tvRegMessage.setTextColor(ContextCompat.getColor(
                this,
                isError ? R.color.status_cancelled_fg : R.color.status_ready_fg
        ));
        tvRegMessage.setVisibility(View.VISIBLE);
    }

    private void setLoading(boolean loading) {
        btnRegister.setEnabled(!loading);
        progressRegister.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
