package com.example.a24rp00603_exam.adapter;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.a24rp00603_exam.R;
import com.example.a24rp00603_exam.model.PrintJob;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class PrintJobAdapter extends RecyclerView.Adapter<PrintJobAdapter.JobViewHolder> {

    public enum Mode {
        REQUESTER_ACTIVE,
        OPERATOR_ACTIVE,
        OPERATOR_CANCELLED
    }

    public interface JobActionListener {
        void onEditJob(PrintJob job);

        void onCancelJob(PrintJob job);

        void onOpenPdf(PrintJob job);

        void onAdvanceStatus(PrintJob job, String nextStatus);
    }

    private final Mode mode;
    private final JobActionListener listener;
    private final List<PrintJob> jobs = new ArrayList<>();

    public PrintJobAdapter(Mode mode, JobActionListener listener) {
        this.mode = mode;
        this.listener = listener;
    }

    public void setJobs(List<PrintJob> newJobs) {
        jobs.clear();
        if (newJobs != null) {
            jobs.addAll(newJobs);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public JobViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_print_job, parent, false);
        return new JobViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull JobViewHolder holder, int position) {
        PrintJob job = jobs.get(position);
        Context ctx = holder.itemView.getContext();

        holder.tvTitle.setText(job.getDocumentTitle());
        holder.tvBadge.setText(job.getDisplayStatus());
        applyBadgeStyle(ctx, holder.tvBadge, job);

        holder.tvChipPages.setText(job.getPageCount() + (job.getPageCount() == 1 ? " page" : " pages"));
        holder.tvChipCopies.setText(job.getCopies() + (job.getCopies() == 1 ? " copy" : " copies"));
        holder.tvChipMode.setText(job.getPrintModeLabel());

        if (mode == Mode.OPERATOR_ACTIVE || mode == Mode.OPERATOR_CANCELLED) {
            holder.layoutRequesterRow.setVisibility(View.VISIBLE);
            String reqDisplay = job.getRequesterName();
            if (!job.getRequesterUsername().isEmpty()) {
                reqDisplay += " (@" + job.getRequesterUsername() + ")";
            }
            holder.tvRequester.setText(reqDisplay);
        } else {
            holder.layoutRequesterRow.setVisibility(View.GONE);
        }

        if (job.isCancelled() && job.getDeletedAt() != null) {
            holder.tvTimestamp.setText("Submitted: " + job.getCreatedAt() + "  •  Cancelled: " + job.getDeletedAt());
        } else {
            holder.tvTimestamp.setText("Submitted: " + job.getCreatedAt());
        }

        holder.btnPrimary.setVisibility(View.GONE);
        holder.btnSecondary.setVisibility(View.GONE);

        if (mode == Mode.REQUESTER_ACTIVE) {
            if (job.isPending()) {
                holder.layoutActions.setVisibility(View.VISIBLE);
                holder.btnPrimary.setVisibility(View.VISIBLE);
                holder.btnPrimary.setText("Edit");
                holder.btnPrimary.setOnClickListener(v -> listener.onEditJob(job));

                holder.btnSecondary.setVisibility(View.VISIBLE);
                holder.btnSecondary.setText("Cancel");
                holder.btnSecondary.setBackgroundColor(ContextCompat.getColor(ctx, R.color.danger_red));
                holder.btnSecondary.setOnClickListener(v -> listener.onCancelJob(job));
            } else {
                holder.layoutActions.setVisibility(View.GONE);
            }
        } else if (mode == Mode.OPERATOR_ACTIVE) {
            holder.layoutActions.setVisibility(View.VISIBLE);
            holder.btnPrimary.setVisibility(View.VISIBLE);
            holder.btnPrimary.setText("Open PDF");
            holder.btnPrimary.setOnClickListener(v -> listener.onOpenPdf(job));

            if (job.isPending()) {
                holder.btnSecondary.setVisibility(View.VISIBLE);
                holder.btnSecondary.setText("Start Printing");
                holder.btnSecondary.setBackgroundColor(ContextCompat.getColor(ctx, R.color.brand_primary));
                holder.btnSecondary.setOnClickListener(v ->
                        listener.onAdvanceStatus(job, PrintJob.STATUS_IN_PROGRESS));
            } else if (job.isInProgress()) {
                holder.btnSecondary.setVisibility(View.VISIBLE);
                holder.btnSecondary.setText("Mark Ready");
                holder.btnSecondary.setBackgroundColor(ContextCompat.getColor(ctx, R.color.brand_secondary));
                holder.btnSecondary.setOnClickListener(v ->
                        listener.onAdvanceStatus(job, PrintJob.STATUS_READY));
            }
        } else {
            holder.layoutActions.setVisibility(View.VISIBLE);
            holder.btnPrimary.setVisibility(View.VISIBLE);
            holder.btnPrimary.setText("Open PDF");
            holder.btnPrimary.setOnClickListener(v -> listener.onOpenPdf(job));
        }
    }

    private void applyBadgeStyle(Context ctx, TextView badge, PrintJob job) {
        int bgColor;
        int fgColor;
        if (job.isCancelled()) {
            bgColor = ContextCompat.getColor(ctx, R.color.status_cancelled_bg);
            fgColor = ContextCompat.getColor(ctx, R.color.status_cancelled_fg);
        } else if (job.isReady()) {
            bgColor = ContextCompat.getColor(ctx, R.color.status_ready_bg);
            fgColor = ContextCompat.getColor(ctx, R.color.status_ready_fg);
        } else if (job.isInProgress()) {
            bgColor = ContextCompat.getColor(ctx, R.color.status_progress_bg);
            fgColor = ContextCompat.getColor(ctx, R.color.status_progress_fg);
        } else {
            bgColor = ContextCompat.getColor(ctx, R.color.status_pending_bg);
            fgColor = ContextCompat.getColor(ctx, R.color.status_pending_fg);
        }
        badge.setTextColor(fgColor);
        if (badge.getBackground() instanceof GradientDrawable) {
            ((GradientDrawable) badge.getBackground().mutate()).setColor(bgColor);
        } else {
            badge.setBackgroundColor(bgColor);
        }
    }

    @Override
    public int getItemCount() {
        return jobs.size();
    }

    static class JobViewHolder extends RecyclerView.ViewHolder {
        final TextView tvTitle;
        final TextView tvBadge;
        final LinearLayout layoutRequesterRow;
        final TextView tvRequester;
        final TextView tvChipPages;
        final TextView tvChipCopies;
        final TextView tvChipMode;
        final TextView tvTimestamp;
        final LinearLayout layoutActions;
        final MaterialButton btnPrimary;
        final MaterialButton btnSecondary;

        JobViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvJobTitle);
            tvBadge = itemView.findViewById(R.id.tvStatusBadge);
            layoutRequesterRow = itemView.findViewById(R.id.layoutRequesterRow);
            tvRequester = itemView.findViewById(R.id.tvRequesterInfo);
            tvChipPages = itemView.findViewById(R.id.tvChipPages);
            tvChipCopies = itemView.findViewById(R.id.tvChipCopies);
            tvChipMode = itemView.findViewById(R.id.tvChipMode);
            tvTimestamp = itemView.findViewById(R.id.tvJobTimestamp);
            layoutActions = itemView.findViewById(R.id.layoutJobActions);
            btnPrimary = itemView.findViewById(R.id.btnPrimaryAction);
            btnSecondary = itemView.findViewById(R.id.btnSecondaryAction);
        }
    }
}
