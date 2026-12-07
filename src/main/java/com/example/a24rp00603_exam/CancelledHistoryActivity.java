package com.example.a24rp00603_exam;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.a24rp00603_exam.adapter.PrintJobAdapter;
import com.example.a24rp00603_exam.model.PrintJob;
import com.example.a24rp00603_exam.model.User;
import com.example.a24rp00603_exam.network.ApiClient;
import com.example.a24rp00603_exam.session.SessionManager;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

import java.util.List;

public class CancelledHistoryActivity extends AppCompatActivity implements PrintJobAdapter.JobActionListener {

    private SessionManager sessionManager;
    private PrintJobAdapter adapter;
    private TextView tvListSummary;
    private View layoutEmptyState;
    private TextView tvEmptyState;
    private ProgressBar progressList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sessionManager = new SessionManager(this);
        User currentUser = sessionManager.getCurrentUser();
        if (currentUser == null || !currentUser.isPrintOperator()) {
            Toast.makeText(this, "Only print operators can view cancelled history.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        setContentView(R.layout.activity_job_list);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        toolbar.setTitle(R.string.cancelled_history_title);

        tvListSummary = findViewById(R.id.tvListSummary);
        layoutEmptyState = findViewById(R.id.layoutEmptyState);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        progressList = findViewById(R.id.progressList);

        RecyclerView rvJobs = findViewById(R.id.rvJobs);
        rvJobs.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PrintJobAdapter(PrintJobAdapter.Mode.OPERATOR_CANCELLED, this);
        rvJobs.setAdapter(adapter);

        MaterialButton btnRefresh = findViewById(R.id.btnRefresh);
        btnRefresh.setOnClickListener(v -> loadCancelledJobs());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadCancelledJobs();
    }

    private void loadCancelledJobs() {
        progressList.setVisibility(View.VISIBLE);
        layoutEmptyState.setVisibility(View.GONE);

        ApiClient.fetchJobs(sessionManager.getToken(), "cancelled", new ApiClient.ApiCallback<>() {
            @Override
            public void onSuccess(List<PrintJob> jobs) {
                progressList.setVisibility(View.GONE);
                adapter.setJobs(jobs);
                tvListSummary.setText(jobs.size() + (jobs.size() == 1 ? " cancelled job" : " cancelled jobs"));
                if (jobs.isEmpty()) {
                    tvEmptyState.setText("No cancelled print requests in history.");
                    layoutEmptyState.setVisibility(View.VISIBLE);
                } else {
                    layoutEmptyState.setVisibility(View.GONE);
                }
            }

            @Override
            public void onError(String message) {
                progressList.setVisibility(View.GONE);
                tvListSummary.setText("Failed to load history");
                new AlertDialog.Builder(CancelledHistoryActivity.this)
                        .setTitle("Error")
                        .setMessage(message)
                        .setPositiveButton("OK", null)
                        .show();
            }
        });
    }

    @Override
    public void onEditJob(PrintJob job) {
    }

    @Override
    public void onCancelJob(PrintJob job) {
    }

    @Override
    public void onOpenPdf(PrintJob job) {
        Intent intent = new Intent(this, PdfViewerActivity.class);
        intent.putExtra(PdfViewerActivity.EXTRA_REQUEST_ID, job.getRequestId());
        intent.putExtra(PdfViewerActivity.EXTRA_DOC_TITLE, job.getDocumentTitle());
        startActivity(intent);
    }

    @Override
    public void onAdvanceStatus(PrintJob job, String nextStatus) {
    }
}
