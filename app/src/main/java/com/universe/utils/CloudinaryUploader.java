package com.universe.utils;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Free image uploader using Cloudinary's unsigned upload API.
 * No SDK needed — just a standard HTTP multipart POST.
 * Free tier: 25 GB storage + 25 GB bandwidth/month.
 *
 * ═══════════════════════════════════════════════════════════
 *  SETUP (one-time, 2 minutes):
 * ═══════════════════════════════════════════════════════════
 *  1. Go to https://cloudinary.com → Sign up free
 *  2. Dashboard → copy your "Cloud name"
 *  3. Settings → Upload → "Add upload preset"
 *     - Preset name: universe_upload
 *     - Signing mode: Unsigned    ← IMPORTANT
 *     - Click Save
 *  4. Replace the 3 constants below with your values:
 *     CLOUD_NAME    = your cloud name (e.g. "dxyz123abc")
 *     UPLOAD_PRESET = "universe_upload"  (the preset you just made)
 * ═══════════════════════════════════════════════════════════
 */
public class CloudinaryUploader {

    // ── REPLACE THESE WITH YOUR OWN VALUES ──────────────────────
    private static final String CLOUD_NAME = "dovnlnia5";    // e.g. "dxyz123abc"
    private static final String UPLOAD_PRESET = "universe_upload";    // unsigned preset name
    // ────────────────────────────────────────────────────────────

    private static final String UPLOAD_URL_BASE =
            "https://api.cloudinary.com/v1_1/" + CLOUD_NAME + "/";

    public interface UploadCallback {
        void onSuccess(String fileUrl);
        void onFailure(String error);
        void onProgress(int percent);
    }

    private static final ExecutorService executor = Executors.newSingleThreadExecutor();
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());

    public static void upload(Context context, Uri fileUri, String folder, UploadCallback callback) {
        executor.execute(() -> {
            try {
                String mimeType = context.getContentResolver().getType(fileUri);
                String resourceType = "image";
                if (mimeType != null && mimeType.contains("pdf")) {
                    resourceType = "raw"; // PDFs should be uploaded as raw/auto
                }

                InputStream inputStream = context.getContentResolver().openInputStream(fileUri);
                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                byte[] chunk = new byte[4096];
                int bytesRead;
                while ((bytesRead = inputStream.read(chunk)) != -1) {
                    buffer.write(chunk, 0, bytesRead);
                }
                inputStream.close();
                byte[] fileBytes = buffer.toByteArray();

                String boundary  = "----UniVerseBoundary" + UUID.randomUUID().toString();
                String lineBreak = "\r\n";

                URL url = new URL(UPLOAD_URL_BASE + (resourceType.equals("raw") ? "raw" : "image") + "/upload");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);

                OutputStream os = conn.getOutputStream();
                os.write(("--" + boundary + lineBreak).getBytes());
                os.write(("Content-Disposition: form-data; name=\"upload_preset\"" + lineBreak + lineBreak + UPLOAD_PRESET + lineBreak).getBytes());
                
                os.write(("--" + boundary + lineBreak).getBytes());
                os.write(("Content-Disposition: form-data; name=\"folder\"" + lineBreak + lineBreak + folder + lineBreak).getBytes());

                os.write(("--" + boundary + lineBreak).getBytes());
                os.write(("Content-Disposition: form-data; name=\"file\"; filename=\"file_" + System.currentTimeMillis() + "\"" + lineBreak).getBytes());
                os.write(("Content-Type: " + (mimeType != null ? mimeType : "application/octet-stream") + lineBreak + lineBreak).getBytes());
                os.write(fileBytes);
                os.write(lineBreak.getBytes());

                os.write(("--" + boundary + "--" + lineBreak).getBytes());
                os.flush();
                os.close();

                int responseCode = conn.getResponseCode();
                InputStream responseStream = (responseCode >= 200 && responseCode < 300) ? conn.getInputStream() : conn.getErrorStream();
                BufferedReader reader = new BufferedReader(new InputStreamReader(responseStream));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) response.append(line);
                reader.close();

                if (responseCode >= 200 && responseCode < 300) {
                    JSONObject json = new JSONObject(response.toString());
                    String secureUrl = json.getString("secure_url");
                    mainHandler.post(() -> callback.onSuccess(secureUrl));
                } else {
                    mainHandler.post(() -> callback.onFailure("Upload failed: " + response.toString()));
                }
            } catch (Exception e) {
                mainHandler.post(() -> callback.onFailure(e.getMessage()));
            }
        });
    }
}
