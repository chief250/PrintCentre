package com.example.a24rp00603_exam;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.badge.BadgeUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.example.a24rp00603_exam.model.PrintJob;
import com.example.a24rp00603_exam.model.User;
import com.example.a24rp00603_exam.network.ApiClient;
import com.example.a24rp00603_exam.session.SessionManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.util.List;
import java.util.Collections;

public class DashboardActivity extends AppCompatActivity {

    private SessionManager sessionManager;
    private TextView tvStatPending;
    private TextView tvStatProgress;
    private TextView tvStatReady;
    private User currentUser;
    private BadgeDrawable notificationBadge;
    private List<PrintJob> notificationJobs = Collections.emptyList();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sessionManager = new SessionManager(this);

        currentUser = sessionManager.getCurrentUser();
        if (currentUser == null) {
            logoutToLogin();
            return;
        }

        setContentView(R.layout.activity_dashboard);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        notificationBadge = BadgeDrawable.create(this);
        notificationBadge.setBackgroundColor(getColor(R.color.danger_red));
        notificationBadge.setBadgeTextColor(getColor(R.color.white));
        notificationBadge.setVisible(false);
        BadgeUtils.attachBadgeDrawable(notificationBadge, toolbar, R.id.action_notifications);
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_notifications) {
                showNotifications();
                return true;
            }
            return false;
        });

        TextView tvAvatarInitials = findViewById(R.id.tvAvatarInitials);
        TextView tvRoleBadge = findViewById(R.id.tvRoleBadge);
        TextView tvWelcomeName = findViewById(R.id.tvWelcomeName);
        TextView tvUsernameSub = findViewById(R.id.tvUsernameSub);
        tvStatPending = findViewById(R.id.tvStatPending);
        tvStatProgress = findViewById(R.id.tvStatProgress);
        tvStatReady = findViewById(R.id.tvStatReady);

        tvAvatarInitials.setText(extractInitials(currentUser.getFullName()));
        tvRoleBadge.setText(currentUser.getRoleDisplayName());
        tvWelcomeName.setText(currentUser.getFullName());
        tvUsernameSub.setText("@" + currentUser.getUsername());

        LinearLayout layoutRequester = findViewById(R.id.layoutRequesterActions);
        LinearLayout layoutOperator = findViewById(R.id.layoutOperatorActions);

        if (currentUser.isPrintOperator()) {
            layoutOperator.setVisibility(View.VISIBLE);
            layoutRequester.setVisibility(View.GONE);

            MaterialCardView cardActiveQueue = findViewById(R.id.cardActiveQueue);
            MaterialCardView cardCancelledHistory = findViewById(R.id.cardCancelledHistory);
            MaterialCardView cardRegisterRequester = findViewById(R.id.cardRegisterRequester);

            cardActiveQueue.setOnClickListener(v ->
                    startActivity(new Intent(this, JobListActivity.class)));

            cardCancelledHistory.setOnClickListener(v ->
                    startActivity(new Intent(this, CancelledHistoryActivity.class)));

            cardRegisterRequester.setOnClickListener(v ->
                    startActivity(new Intent(this, RegisterRequesterActivity.class)));
        } else {
            layoutRequester.setVisibility(View.VISIBLE);
            layoutOperator.setVisibility(View.GONE);

            MaterialCardView cardSubmitJob = findViewById(R.id.cardSubmitJob);
            MaterialCardView cardTrackMyJobs = findViewById(R.id.cardTrackMyJobs);

            cardSubmitJob.setOnClickListener(v ->
                    startActivity(new Intent(this, RequestFormActivity.class)));

            cardTrackMyJobs.setOnClickListener(v ->
                    startActivity(new Intent(this, JobListActivity.class)));
        }

        MaterialButton btnLogout = findViewById(R.id.btnLogout);
        btnLogout.setOnClickListener(v -> logoutToLogin());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshQuickStats();
    }

    private void refreshQuickStats() {
        String token = sessionManager.getToken();
        if (token == null || token.isEmpty()) {
            return;
        }
        ApiClient.fetchJobs(token, "active", new ApiClient.ApiCallback<>() {
            @Override
            public void onSuccess(List<PrintJob> jobs) {
                notificationJobs = jobs;
                notificationBadge.setNumber(jobs.size());
                notificationBadge.setVisible(!jobs.isEmpty());

                int pending = 0;
                int inProgress = 0;
                int ready = 0;
                for (PrintJob job : jobs) {
                    if (job.isPending()) {
                        pending++;
                    } else if (job.isInProgress()) {
                        inProgress++;
                    } else if (job.isReady()) {
                        ready++;
                    }
                }
                tvStatPending.setText(String.valueOf(pending));
                tvStatProgress.setText(String.valueOf(inProgress));
                tvStatReady.setText(String.valueOf(ready));
            }

            @Override
            public void onError(String message) {
                // Keep previous or '-' values quietly on dashboard summary
            }
        });
    }

    private void showNotifications() {
        if (notificationJobs.isEmpty()) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Notifications")
                    .setMessage("You're all caught up. There are no active print jobs.")
                    .setPositiveButton("Done", null)
                    .show();
            return;
        }

        String[] messages = new String[notificationJobs.size()];
        for (int i = 0; i < notificationJobs.size(); i++) {
            PrintJob job = notificationJobs.get(i);
            String statusMessage;
            if (currentUser.isPrintOperator() && job.isPending()) {
                statusMessage = "New print request · Pending";
            } else if (job.isInProgress()) {
                statusMessage = currentUser.isPrintOperator()
                        ? "Printing in progress"
                        : "Your job is in progress";
            } else if (job.isReady()) {
                statusMessage = currentUser.isPrintOperator()
                        ? "Ready for collection"
                        : "Your job is ready for collection";
            } else {
                statusMessage = "Waiting for printing · Pending";
            }
            messages[i] = job.getDocumentTitle() + "\n" + statusMessage;
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle("Notifications · " + notificationJobs.size())
                .setItems(messages, (dialog, which) ->
                        startActivity(new Intent(this, JobListActivity.class)))
                .setNegativeButton("Close", null)
                .show();
    }

    private String extractInitials(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) {
            return "PC";
        }
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        }
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase();
    }

    private void logoutToLogin() {
        sessionManager.clearSession();
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
