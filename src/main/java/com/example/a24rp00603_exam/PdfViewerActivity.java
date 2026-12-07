package com.example.a24rp00603_exam;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.example.a24rp00603_exam.network.ApiClient;
import com.example.a24rp00603_exam.session.SessionManager;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

import java.io.File;
import java.io.IOException;

public class PdfViewerActivity extends AppCompatActivity {

    public static final String EXTRA_REQUEST_ID = "extra_request_id";
    public static final String EXTRA_DOC_TITLE = "extra_doc_title";

    private ImageView ivPdfPage;
    private ProgressBar progressPdf;
    private TextView tvPdfError;
    private TextView tvPageIndicator;
    private MaterialButton btnPrevPage;
    private MaterialButton btnNextPage;
    private MaterialButton btnOpenExternalPdf;

    private File downloadedPdf;
    private ParcelFileDescriptor fileDescriptor;
    private PdfRenderer pdfRenderer;
    private PdfRenderer.Page currentPage;
    private int pageIndex = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pdf_viewer);

        int requestId = getIntent().getIntExtra(EXTRA_REQUEST_ID, 0);
        String docTitle = getIntent().getStringExtra(EXTRA_DOC_TITLE);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        if (docTitle != null && !docTitle.isEmpty()) {
            toolbar.setTitle(docTitle);
        }

        ivPdfPage = findViewById(R.id.ivPdfPage);
        progressPdf = findViewById(R.id.progressPdf);
        tvPdfError = findViewById(R.id.tvPdfError);
        tvPageIndicator = findViewById(R.id.tvPageIndicator);
        btnPrevPage = findViewById(R.id.btnPrevPage);
        btnNextPage = findViewById(R.id.btnNextPage);
        btnOpenExternalPdf = findViewById(R.id.btnOpenExternalPdf);

        btnPrevPage.setEnabled(false);
        btnNextPage.setEnabled(false);

        btnPrevPage.setOnClickListener(v -> showPage(pageIndex - 1));
        btnNextPage.setOnClickListener(v -> showPage(pageIndex + 1));
        btnOpenExternalPdf.setOnClickListener(v -> openExternally());

        SessionManager sessionManager = new SessionManager(this);
        if (requestId <= 0 || !sessionManager.isLoggedIn()) {
            showError("Invalid print job or expired session.");
            return;
        }

        ApiClient.downloadPdf(this, sessionManager.getToken(), requestId, new ApiClient.ApiCallback<>() {
            @Override
            public void onSuccess(File file) {
                downloadedPdf = file;
                progressPdf.setVisibility(View.GONE);
                btnOpenExternalPdf.setEnabled(true);
                openRenderer(file);
            }

            @Override
            public void onError(String message) {
                progressPdf.setVisibility(View.GONE);
                showError(message);
            }
        });
    }

    private void openRenderer(File file) {
        try {
            fileDescriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
            pdfRenderer = new PdfRenderer(fileDescriptor);
            if (pdfRenderer.getPageCount() == 0) {
                showError("This PDF document has 0 pages.");
                return;
            }
            showPage(0);
        } catch (Exception e) {
            showError("Unable to render PDF preview in-app. You can try opening externally.");
        }
    }

    private void showPage(int index) {
        if (pdfRenderer == null || index < 0 || index >= pdfRenderer.getPageCount()) {
            return;
        }
        if (currentPage != null) {
            currentPage.close();
        }
        pageIndex = index;
        currentPage = pdfRenderer.openPage(index);

        int width = Math.max(currentPage.getWidth() * 2, 720);
        int height = (int) ((float) width * currentPage.getHeight() / Math.max(currentPage.getWidth(), 1));
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(Color.WHITE);
        currentPage.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);

        ivPdfPage.setImageBitmap(bitmap);
        tvPageIndicator.setText("Page " + (pageIndex + 1) + " of " + pdfRenderer.getPageCount());
        btnPrevPage.setEnabled(pageIndex > 0);
        btnNextPage.setEnabled(pageIndex + 1 < pdfRenderer.getPageCount());
    }

    private void openExternally() {
        if (downloadedPdf == null || !downloadedPdf.exists()) {
            return;
        }
        Uri contentUri = FileProvider.getUriForFile(
                this,
                getPackageName() + ".fileprovider",
                downloadedPdf
        );
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(contentUri, "application/pdf");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(Intent.createChooser(intent, "Open PDF with"));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "No external PDF viewer installed on this device.", Toast.LENGTH_LONG).show();
        }
    }

    private void showError(String msg) {
        tvPdfError.setText(msg);
        tvPdfError.setVisibility(View.VISIBLE);
        tvPageIndicator.setText("Error");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            if (currentPage != null) {
                currentPage.close();
            }
            if (pdfRenderer != null) {
                pdfRenderer.close();
            }
            if (fileDescriptor != null) {
                fileDescriptor.close();
            }
        } catch (IOException ignored) {
        }
    }
}
