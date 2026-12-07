package com.example.a24rp00603_exam;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.a24rp00603_exam.model.PrintJob;
import com.example.a24rp00603_exam.model.User;
import com.example.a24rp00603_exam.network.ApiClient;
import com.example.a24rp00603_exam.session.SessionManager;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class RequestFormActivity extends AppCompatActivity {

    public static final String EXTRA_JOB = "extra_job";

    private TextInputLayout tilDocTitle;
    private TextInputLayout tilPageCount;
    private TextInputLayout tilCopies;
    private TextInputEditText etDocTitle;
    private TextInputEditText etPageCount;
    private TextInputEditText etCopies;
    private RadioButton rbBlackAndWhite;
    private RadioButton rbColour;
    private TextView tvSelectedPdf;
    private TextView tvFormError;
    private MaterialButton btnPickPdf;
    private MaterialButton btnSubmitJob;
    private ProgressBar progressForm;

    private SessionManager sessionManager;
    private PrintJob editingJob;
    private Uri selectedPdfUri;

    private final ActivityResultLauncher<String[]> pdfPickerLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) {
                    try {
                        getContentResolver().takePersistableUriPermission(
                                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    } catch (SecurityException ignored) {
                    }
                    String fileName = ApiClient.resolveFileName(this, uri);
                    String mime = getContentResolver().getType(uri);
                    boolean isPdf = "application/pdf".equalsIgnoreCase(mime)
                            || fileName.toLowerCase().endsWith(".pdf");
                    if (!isPdf) {
                        showError("Please select a valid PDF (.pdf) file.");
                        return;
                    }
                    selectedPdfUri = uri;
                    tvFormError.setVisibility(View.GONE);
                    tvSelectedPdf.setText("Selected: " + fileName);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sessionManager = new SessionManager(this);
        User currentUser = sessionManager.getCurrentUser();
        if (currentUser == null || !currentUser.isStaffRequester()) {
            Toast.makeText(this, "Only staff requesters can submit or edit print jobs.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        setContentView(R.layout.activity_request_form);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        tilDocTitle = findViewById(R.id.tilDocTitle);
        tilPageCount = findViewById(R.id.tilPageCount);
        tilCopies = findViewById(R.id.tilCopies);
        etDocTitle = findViewById(R.id.etDocTitle);
        etPageCount = findViewById(R.id.etPageCount);
        etCopies = findViewById(R.id.etCopies);
        rbBlackAndWhite = findViewById(R.id.rbBlackAndWhite);
        rbColour = findViewById(R.id.rbColour);
        tvSelectedPdf = findViewById(R.id.tvSelectedPdf);
        tvFormError = findViewById(R.id.tvFormError);
        btnPickPdf = findViewById(R.id.btnPickPdf);
        btnSubmitJob = findViewById(R.id.btnSubmitJob);
        progressForm = findViewById(R.id.progressForm);

        editingJob = (PrintJob) getIntent().getSerializableExtra(EXTRA_JOB);
        if (editingJob != null) {
            toolbar.setTitle(R.string.edit_job_title);
            btnSubmitJob.setText("Save Changes");
            etDocTitle.setText(editingJob.getDocumentTitle());
            etPageCount.setText(String.valueOf(editingJob.getPageCount()));
            etCopies.setText(String.valueOf(editingJob.getCopies()));
            if (PrintJob.MODE_COLOUR.equals(editingJob.getPrintMode())) {
                rbColour.setChecked(true);
            } else {
                rbBlackAndWhite.setChecked(true);
            }
            tvSelectedPdf.setText("Existing PDF attached (optional: choose new PDF)");
        }

        btnPickPdf.setOnClickListener(v -> pdfPickerLauncher.launch(new String[]{"application/pdf"}));
        btnSubmitJob.setOnClickListener(v -> validateAndSubmit());
    }

    private void validateAndSubmit() {
        tilDocTitle.setError(null);
        tilPageCount.setError(null);
        tilCopies.setError(null);
        tvFormError.setVisibility(View.GONE);

        String title = etDocTitle.getText() != null ? etDocTitle.getText().toString().trim() : "";
        String pagesStr = etPageCount.getText() != null ? etPageCount.getText().toString().trim() : "";
        String copiesStr = etCopies.getText() != null ? etCopies.getText().toString().trim() : "";

        boolean valid = true;
        if (title.isEmpty()) {
            tilDocTitle.setError("Document title is required");
            valid = false;
        }

        int pageCount = 0;
        try {
            pageCount = Integer.parseInt(pagesStr);
            if (pageCount < 1) {
                tilPageCount.setError("Must be at least 1");
                valid = false;
            }
        } catch (NumberFormatException e) {
            tilPageCount.setError("Enter a valid page count");
            valid = false;
        }

        int copies = 0;
        try {
            copies = Integer.parseInt(copiesStr);
            if (copies < 1) {
                tilCopies.setError("Must be at least 1");
                valid = false;
            }
        } catch (NumberFormatException e) {
            tilCopies.setError("Enter a valid number of copies");
            valid = false;
        }

        if (editingJob == null && selectedPdfUri == null) {
            showError("Please choose a PDF file to upload.");
            valid = false;
        }

        if (!valid) {
            return;
        }

        String printMode = rbColour.isChecked() ? PrintJob.MODE_COLOUR : PrintJob.MODE_BW;
        String token = sessionManager.getToken();

        setLoading(true);
        if (editingJob == null) {
            ApiClient.submitJob(
                    this,
                    token,
                    title,
                    pageCount,
                    copies,
                    printMode,
                    selectedPdfUri,
                    new ApiClient.ApiCallback<>() {
                        @Override
                        public void onSuccess(PrintJob job) {
                            setLoading(false);
                            Toast.makeText(
                                    RequestFormActivity.this,
                                    "Print request submitted as Pending.",
                                    Toast.LENGTH_LONG
                            ).show();
                            setResult(RESULT_OK);
                            finish();
                        }

                        @Override
                        public void onError(String message) {
                            setLoading(false);
                            showError(message);
                        }
                    }
            );
        } else {
            ApiClient.editJob(
                    this,
                    token,
                    editingJob.getRequestId(),
                    title,
                    pageCount,
                    copies,
                    printMode,
                    selectedPdfUri,
                    new ApiClient.ApiCallback<>() {
                        @Override
                        public void onSuccess(PrintJob job) {
                            setLoading(false);
                            Toast.makeText(
                                    RequestFormActivity.this,
                                    "Print request updated successfully.",
                                    Toast.LENGTH_LONG
                            ).show();
                            setResult(RESULT_OK);
                            finish();
                        }

                        @Override
                        public void onError(String message) {
                            setLoading(false);
                            showError(message);
                        }
                    }
            );
        }
    }

    private void showError(String message) {
        tvFormError.setText(message);
        tvFormError.setVisibility(View.VISIBLE);
    }

    private void setLoading(boolean loading) {
        btnSubmitJob.setEnabled(!loading);
        btnPickPdf.setEnabled(!loading);
        progressForm.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
