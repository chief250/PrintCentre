package com.example.a24rp00603_exam.model;

import org.json.JSONObject;

import java.io.Serializable;

public class PrintJob implements Serializable {
    public static final String STATUS_PENDING = "pending";
    public static final String STATUS_IN_PROGRESS = "in_progress";
    public static final String STATUS_READY = "ready";

    public static final String MODE_BW = "black_and_white";
    public static final String MODE_COLOUR = "colour";

    private final int requestId;
    private final int requesterId;
    private final String requesterName;
    private final String requesterUsername;
    private final String documentTitle;
    private final int pageCount;
    private final int copies;
    private final String printMode;
    private final String filePath;
    private final String status;
    private final String displayStatus;
    private final boolean cancelled;
    private final String createdAt;
    private final String deletedAt;

    public PrintJob(
            int requestId,
            int requesterId,
            String requesterName,
            String requesterUsername,
            String documentTitle,
            int pageCount,
            int copies,
            String printMode,
            String filePath,
            String status,
            String displayStatus,
            boolean cancelled,
            String createdAt,
            String deletedAt
    ) {
        this.requestId = requestId;
        this.requesterId = requesterId;
        this.requesterName = requesterName;
        this.requesterUsername = requesterUsername;
        this.documentTitle = documentTitle;
        this.pageCount = pageCount;
        this.copies = copies;
        this.printMode = printMode;
        this.filePath = filePath;
        this.status = status;
        this.displayStatus = displayStatus;
        this.cancelled = cancelled;
        this.createdAt = createdAt;
        this.deletedAt = deletedAt;
    }

    public static PrintJob fromJson(JSONObject obj) {
        String deletedAt = obj.isNull("deleted_at") ? null : obj.optString("deleted_at", null);
        return new PrintJob(
                obj.optInt("request_id", 0),
                obj.optInt("requester_id", 0),
                obj.optString("requester_name", ""),
                obj.optString("requester_username", ""),
                obj.optString("document_title", ""),
                obj.optInt("page_count", 1),
                obj.optInt("copies", 1),
                obj.optString("print_mode", MODE_BW),
                obj.optString("file_path", ""),
                obj.optString("status", STATUS_PENDING),
                obj.optString("display_status", "Pending"),
                obj.optBoolean("is_cancelled", deletedAt != null),
                obj.optString("created_at", ""),
                deletedAt
        );
    }

    public int getRequestId() {
        return requestId;
    }

    public int getRequesterId() {
        return requesterId;
    }

    public String getRequesterName() {
        return requesterName;
    }

    public String getRequesterUsername() {
        return requesterUsername;
    }

    public String getDocumentTitle() {
        return documentTitle;
    }

    public int getPageCount() {
        return pageCount;
    }

    public int getCopies() {
        return copies;
    }

    public String getPrintMode() {
        return printMode;
    }

    public String getPrintModeLabel() {
        return MODE_COLOUR.equals(printMode) ? "Colour" : "Black & White";
    }

    public String getFilePath() {
        return filePath;
    }

    public String getStatus() {
        return status;
    }

    public String getDisplayStatus() {
        return displayStatus;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public boolean isPending() {
        return !cancelled && STATUS_PENDING.equals(status);
    }

    public boolean isInProgress() {
        return !cancelled && STATUS_IN_PROGRESS.equals(status);
    }

    public boolean isReady() {
        return !cancelled && STATUS_READY.equals(status);
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public String getDeletedAt() {
        return deletedAt;
    }
}
