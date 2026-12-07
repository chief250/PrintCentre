package com.example.a24rp00603_exam.network;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;

import com.example.a24rp00603_exam.BuildConfig;
import com.example.a24rp00603_exam.model.PrintJob;
import com.example.a24rp00603_exam.model.User;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.ConnectException;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ApiClient {

    public interface ApiCallback<T> {
        void onSuccess(T result);

        void onError(String message);
    }

    public static class LoginResult {
        public final String token;
        public final User user;

        public LoginResult(String token, User user) {
            this.token = token;
            this.user = user;
        }
    }

    private static final int CONNECT_TIMEOUT_MS = 15000;
    private static final int READ_TIMEOUT_MS = 25000;
    private static final ExecutorService EXECUTOR = Executors.newCachedThreadPool();
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    public static String getBaseUrl() {
        String url = BuildConfig.API_BASE_URL;
        return url.endsWith("/") ? url : url + "/";
    }

    public static void login(String username, String password, ApiCallback<LoginResult> callback) {
        EXECUTOR.execute(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("username", username);
                body.put("password", password);
                JSONObject res = requestJson("POST", "login.php", null, body);
                String token = res.optString("token", "");
                JSONObject userObj = res.optJSONObject("user");
                if (token.isEmpty() || userObj == null) {
                    postError(callback, "Invalid server response during login.");
                    return;
                }
                postSuccess(callback, new LoginResult(token, User.fromJson(userObj)));
            } catch (Exception e) {
                postError(callback, friendlyError(e));
            }
        });
    }

    public static void registerRequester(
            String token,
            String fullName,
            String username,
            String password,
            ApiCallback<User> callback
    ) {
        EXECUTOR.execute(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("full_name", fullName);
                body.put("username", username);
                body.put("password", password);
                JSONObject res = requestJson("POST", "register_requester.php", token, body);
                JSONObject userObj = res.optJSONObject("user");
                if (userObj == null) {
                    postError(callback, res.optString("message", "Account registered."));
                    return;
                }
                postSuccess(callback, User.fromJson(userObj));
            } catch (Exception e) {
                postError(callback, friendlyError(e));
            }
        });
    }

    public static void fetchJobs(String token, String view, ApiCallback<List<PrintJob>> callback) {
        EXECUTOR.execute(() -> {
            try {
                JSONObject res = requestJson("GET", "jobs.php?view=" + view, token, null);
                JSONArray arr = res.optJSONArray("jobs");
                List<PrintJob> jobs = new ArrayList<>();
                if (arr != null) {
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject item = arr.optJSONObject(i);
                        if (item != null) {
                            jobs.add(PrintJob.fromJson(item));
                        }
                    }
                }
                postSuccess(callback, jobs);
            } catch (Exception e) {
                postError(callback, friendlyError(e));
            }
        });
    }

    public static void submitJob(
            Context context,
            String token,
            String title,
            int pageCount,
            int copies,
            String printMode,
            Uri pdfUri,
            ApiCallback<PrintJob> callback
    ) {
        EXECUTOR.execute(() -> {
            try {
                JSONObject res = requestMultipart(
                        context,
                        "submit_job.php",
                        token,
                        0,
                        title,
                        pageCount,
                        copies,
                        printMode,
                        pdfUri
                );
                JSONObject jobObj = res.optJSONObject("job");
                postSuccess(callback, jobObj != null ? PrintJob.fromJson(jobObj) : null);
            } catch (Exception e) {
                postError(callback, friendlyError(e));
            }
        });
    }

    public static void editJob(
            Context context,
            String token,
            int requestId,
            String title,
            int pageCount,
            int copies,
            String printMode,
            Uri optionalPdfUri,
            ApiCallback<PrintJob> callback
    ) {
        EXECUTOR.execute(() -> {
            try {
                JSONObject res;
                if (optionalPdfUri != null) {
                    res = requestMultipart(
                            context,
                            "edit_job.php",
                            token,
                            requestId,
                            title,
                            pageCount,
                            copies,
                            printMode,
                            optionalPdfUri
                    );
                } else {
                    JSONObject body = new JSONObject();
                    body.put("request_id", requestId);
                    body.put("document_title", title);
                    body.put("page_count", pageCount);
                    body.put("copies", copies);
                    body.put("print_mode", printMode);
                    res = requestJson("POST", "edit_job.php", token, body);
                }
                JSONObject jobObj = res.optJSONObject("job");
                postSuccess(callback, jobObj != null ? PrintJob.fromJson(jobObj) : null);
            } catch (Exception e) {
                postError(callback, friendlyError(e));
            }
        });
    }

    public static void cancelJob(String token, int requestId, ApiCallback<String> callback) {
        EXECUTOR.execute(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("request_id", requestId);
                JSONObject res = requestJson("POST", "cancel_job.php", token, body);
                postSuccess(callback, res.optString("message", "Print request cancelled."));
            } catch (Exception e) {
                postError(callback, friendlyError(e));
            }
        });
    }

    public static void updateJobStatus(
            String token,
            int requestId,
            String targetStatus,
            ApiCallback<PrintJob> callback
    ) {
        EXECUTOR.execute(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("request_id", requestId);
                body.put("status", targetStatus);
                JSONObject res = requestJson("POST", "update_status.php", token, body);
                JSONObject jobObj = res.optJSONObject("job");
                postSuccess(callback, jobObj != null ? PrintJob.fromJson(jobObj) : null);
            } catch (Exception e) {
                postError(callback, friendlyError(e));
            }
        });
    }

    public static void downloadPdf(
            Context context,
            String token,
            int requestId,
            ApiCallback<File> callback
    ) {
        EXECUTOR.execute(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(getBaseUrl() + "download_pdf.php?request_id=" + requestId);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
                conn.setReadTimeout(READ_TIMEOUT_MS);
                applyAuthHeaders(conn, token);

                int code = conn.getResponseCode();
                if (code < 200 || code >= 300) {
                    String errBody = readStream(conn.getErrorStream());
                    throw new ApiException(extractMessage(errBody, "Failed to download PDF (HTTP " + code + ")."));
                }

                File pdfDir = new File(context.getCacheDir(), "pdfs");
                if (!pdfDir.exists() && !pdfDir.mkdirs()) {
                    throw new IOException("Unable to create cache folder for PDFs.");
                }
                File targetFile = new File(pdfDir, "print_job_" + requestId + ".pdf");
                try (InputStream in = new BufferedInputStream(conn.getInputStream());
                     FileOutputStream out = new FileOutputStream(targetFile)) {
                    byte[] buffer = new byte[8192];
                    int read;
                    while ((read = in.read(buffer)) != -1) {
                        out.write(buffer, 0, read);
                    }
                    out.flush();
                }

                if (targetFile.length() == 0) {
                    throw new ApiException("Downloaded PDF is empty.");
                }
                postSuccess(callback, targetFile);
            } catch (Exception e) {
                postError(callback, friendlyError(e));
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }
        });
    }

    private static JSONObject requestJson(
            String method,
            String endpoint,
            String token,
            JSONObject body
    ) throws IOException, JSONException, ApiException {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(getBaseUrl() + endpoint);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod(method);
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setRequestProperty("Accept", "application/json");
            applyAuthHeaders(conn, token);

            if (body != null) {
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(bytes);
                    os.flush();
                }
            }

            return parseJsonResponse(conn);
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private static JSONObject requestMultipart(
            Context context,
            String endpoint,
            String token,
            int requestId,
            String title,
            int pageCount,
            int copies,
            String printMode,
            Uri pdfUri
    ) throws IOException, JSONException, ApiException {
        String boundary = "----PrintCentreBoundary" + UUID.randomUUID().toString().replace("-", "");
        HttpURLConnection conn = null;
        try {
            URL url = new URL(getBaseUrl() + endpoint);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setDoInput(true);
            conn.setDoOutput(true);
            conn.setUseCaches(false);
            conn.setChunkedStreamingMode(0);
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
            applyAuthHeaders(conn, token);

            try (DataOutputStream dos = new DataOutputStream(conn.getOutputStream())) {
                if (requestId > 0) {
                    writeFormField(dos, boundary, "request_id", String.valueOf(requestId));
                }
                writeFormField(dos, boundary, "document_title", title);
                writeFormField(dos, boundary, "page_count", String.valueOf(pageCount));
                writeFormField(dos, boundary, "copies", String.valueOf(copies));
                writeFormField(dos, boundary, "print_mode", printMode);

                String fileName = resolveFileName(context, pdfUri);
                if (!fileName.toLowerCase().endsWith(".pdf")) {
                    fileName = fileName + ".pdf";
                }

                dos.writeBytes("--" + boundary + "\r\n");
                dos.writeBytes("Content-Disposition: form-data; name=\"pdf_file\"; filename=\"" + fileName + "\"\r\n");
                dos.writeBytes("Content-Type: application/pdf\r\n\r\n");

                ContentResolver resolver = context.getContentResolver();
                try (InputStream fileIn = resolver.openInputStream(pdfUri)) {
                    if (fileIn == null) {
                        throw new ApiException("Could not open the selected PDF file.");
                    }
                    byte[] buffer = new byte[8192];
                    int bytesRead;
                    while ((bytesRead = fileIn.read(buffer)) != -1) {
                        dos.write(buffer, 0, bytesRead);
                    }
                }
                dos.writeBytes("\r\n");
                dos.writeBytes("--" + boundary + "--\r\n");
                dos.flush();
            }

            return parseJsonResponse(conn);
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private static void writeFormField(DataOutputStream dos, String boundary, String name, String value)
            throws IOException {
        dos.writeBytes("--" + boundary + "\r\n");
        dos.writeBytes("Content-Disposition: form-data; name=\"" + name + "\"\r\n\r\n");
        dos.write(value.getBytes(StandardCharsets.UTF_8));
        dos.writeBytes("\r\n");
    }

    private static JSONObject parseJsonResponse(HttpURLConnection conn)
            throws IOException, JSONException, ApiException {
        int code = conn.getResponseCode();
        InputStream stream = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
        String raw = readStream(stream);
        JSONObject json;
        try {
            json = new JSONObject(raw);
        } catch (JSONException e) {
            throw new ApiException("Unexpected server response (HTTP " + code + ").");
        }

        boolean success = json.optBoolean("success", code >= 200 && code < 300);
        if (code < 200 || code >= 300 || !success) {
            throw new ApiException(json.optString("message", "Request failed (HTTP " + code + ")."));
        }
        return json;
    }

    private static void applyAuthHeaders(HttpURLConnection conn, String token) {
        if (token != null && !token.isEmpty()) {
            conn.setRequestProperty("Authorization", "Bearer " + token);
            conn.setRequestProperty("X-Auth-Token", token);
        }
    }

    private static String readStream(InputStream stream) throws IOException {
        if (stream == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString();
    }

    private static String extractMessage(String raw, String fallback) {
        if (raw == null || raw.trim().isEmpty()) {
            return fallback;
        }
        try {
            JSONObject obj = new JSONObject(raw);
            return obj.optString("message", fallback);
        } catch (JSONException e) {
            return fallback;
        }
    }

    public static String resolveFileName(Context context, Uri uri) {
        String name = "document.pdf";
        if (uri == null) {
            return name;
        }
        try (Cursor cursor = context.getContentResolver().query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) {
                    String candidate = cursor.getString(idx);
                    if (candidate != null && !candidate.trim().isEmpty()) {
                        name = candidate.trim();
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return name;
    }

    private static String friendlyError(Exception e) {
        if (e instanceof ApiException) {
            return e.getMessage();
        }
        if (e instanceof UnknownHostException || e instanceof ConnectException) {
            return "Unable to reach the server. Please check your internet connection or hosted API URL.";
        }
        if (e instanceof SocketTimeoutException) {
            return "Server connection timed out. Please try again.";
        }
        if (e instanceof IOException) {
            return "Network error while contacting server: " + e.getMessage();
        }
        return e.getMessage() != null ? e.getMessage() : "An unexpected error occurred.";
    }

    private static <T> void postSuccess(ApiCallback<T> callback, T result) {
        MAIN_HANDLER.post(() -> callback.onSuccess(result));
    }

    private static <T> void postError(ApiCallback<T> callback, String message) {
        MAIN_HANDLER.post(() -> callback.onError(message));
    }

    private static class ApiException extends Exception {
        ApiException(String message) {
            super(message);
        }
    }
}
