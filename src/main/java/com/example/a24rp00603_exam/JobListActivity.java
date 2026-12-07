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

public class JobListActivity extends AppCompatActivity implements PrintJobAdapter.JobActionListener {

    private SessionManager sessionManager;
    private User currentUser;
    private PrintJobAdapter adapter;
    private TextView tvListSummary;
    private View layoutEmptyState;
    private TextView tvEmptyState;
    private ProgressBar progressList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sessionManager = new SessionManager(this);
        currentUser = sessionManager.getCurrentUser();
        if (currentUser == null) {
            finish();
            return;
        }

        setContentView(R.layout.activity_job_list);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        toolbar.setTitle(currentUser.isPrintOperator() ? R.string.active_jobs_title : R.string.my_jobs_title);

        tvListSummary = findViewById(R.id.tvListSummary);
        layoutEmptyState = findViewById(R.id.layoutEmptyState);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        progressList = findViewById(R.id.progressList);

        RecyclerView rvJobs = findViewById(R.id.rvJobs);
        rvJobs.setLayoutManager(new LinearLayoutManager(this));

        PrintJobAdapter.Mode mode = currentUser.isPrintOperator()
                ? PrintJobAdapter.Mode.OPERATOR_ACTIVE
                : PrintJobAdapter.Mode.REQUESTER_ACTIVE;
        adapter = new PrintJobAdapter(mode, this);
        rvJobs.setAdapter(adapter);

        MaterialButton btnRefresh = findViewById(R.id.btnRefresh);
        btnRefresh.setOnClickListener(v -> loadJobs());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadJobs();
    }

    private void loadJobs() {
        progressList.setVisibility(View.VISIBLE);
        layoutEmptyState.setVisibility(View.GONE);

        ApiClient.fetchJobs(sessionManager.getToken(), "active", new ApiClient.ApiCallback<>() {
            @Override
            public void onSuccess(List<PrintJob> jobs) {
                progressList.setVisibility(View.GONE);
                adapter.setJobs(jobs);
                tvListSummary.setText(jobs.size() + (jobs.size() == 1 ? " active job" : " active jobs"));
                if (jobs.isEmpty()) {
                    tvEmptyState.setText(currentUser.isPrintOperator()
                            ? "There are no active print requests."
                            : "You have no active print requests. Submit one from the dashboard.");
                    layoutEmptyState.setVisibility(View.VISIBLE);
                } else {
                    layoutEmptyState.setVisibility(View.GONE);
                }
            }

            @Override
            public void onError(String message) {
                progressList.setVisibility(View.GONE);
                tvListSummary.setText("Failed to load jobs");
                showErrorDialog("Connection / Server Error", message);
            }
        });
    }

    @Override
    public void onEditJob(PrintJob job) {
        Intent intent = new Intent(this, RequestFormActivity.class);
        intent.putExtra(RequestFormActivity.EXTRA_JOB, job);
        startActivity(intent);
    }

    @Override
    public void onCancelJob(PrintJob job) {
        new AlertDialog.Builder(this)
                .setTitle("Cancel Print Request")
                .setMessage("Are you sure you want to cancel \"" + job.getDocumentTitle() + "\"? It will be moved to Cancelled history.")
                .setNegativeButton("Keep Job", null)
                .setPositiveButton("Cancel Job", (dialog, which) -> performCancel(job))
                .show();
    }

    private void performCancel(PrintJob job) {
        progressList.setVisibility(View.VISIBLE);
        ApiClient.cancelJob(sessionManager.getToken(), job.getRequestId(), new ApiClient.ApiCallback<>() {
            @Override
            public void onSuccess(String message) {
                Toast.makeText(JobListActivity.this, message, Toast.LENGTH_LONG).show();
                loadJobs();
            }

            @Override
            public void onError(String message) {
                progressList.setVisibility(View.GONE);
                showErrorDialog("Cancel Failed", message);
            }
        });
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
        String label = PrintJob.STATUS_READY.equals(nextStatus) ? "Ready" : "In Progress";
        progressList.setVisibility(View.VISIBLE);
        ApiClient.updateJobStatus(sessionManager.getToken(), job.getRequestId(), nextStatus, new ApiClient.ApiCallback<>() {
            @Override
            public void onSuccess(PrintJob updated) {
                Toast.makeText(
                        JobListActivity.this,
                        "Job marked as " + label + ".",
                        Toast.LENGTH_SHORT
                ).show();
                loadJobs();
            }

            @Override
            public void onError(String message) {
                progressList.setVisibility(View.GONE);
                showErrorDialog("Status Update Failed", message);
            }
        });
    }

    private void showErrorDialog(String title, String message) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show();
    }
}
