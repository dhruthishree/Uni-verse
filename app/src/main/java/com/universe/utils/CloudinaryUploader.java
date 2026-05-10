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

    private static final String UPLOAD_URL =
            "https://api.cloudinary.com/v1_1/" + CLOUD_NAME + "/image/upload";

    public interface UploadCallback {
        void onSuccess(String imageUrl);
        void onFailure(String error);
        void onProgress(int percent); // 0-100
    }

    private static final ExecutorService executor = Executors.newSingleThreadExecutor();
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());

    /**
     * Uploads an image from the device to Cloudinary.
     * Runs on a background thread, callbacks delivered on main thread.
     *
     * @param context  Activity context
     * @param imageUri URI from gallery picker (ActivityResultContracts.GetContent)
     * @param folder   Folder on Cloudinary: "posts" or "profiles"
     * @param callback Result callback
     */
    public static void upload(Context context, Uri imageUri, String folder, UploadCallback callback) {
        executor.execute(() -> {
            try {
                // Read image bytes from URI
                InputStream inputStream = context.getContentResolver().openInputStream(imageUri);
                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                byte[] chunk = new byte[4096];
                int bytesRead;
                int totalRead = 0;
                while ((bytesRead = inputStream.read(chunk)) != -1) {
                    buffer.write(chunk, 0, bytesRead);
                    totalRead += bytesRead;
                }
                inputStream.close();
                byte[] imageBytes = buffer.toByteArray();

                // Build multipart request
                String boundary  = "----UniVerseBoundary" + UUID.randomUUID().toString();
                String lineBreak = "\r\n";

                URL url = new URL(UPLOAD_URL);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);

                OutputStream os = conn.getOutputStream();

                // Field: upload_preset
                String presetPart = "--" + boundary + lineBreak
                        + "Content-Disposition: form-data; name=\"upload_preset\"" + lineBreak
                        + lineBreak + UPLOAD_PRESET + lineBreak;
                os.write(presetPart.getBytes());

                // Field: folder
                String folderPart = "--" + boundary + lineBreak
                        + "Content-Disposition: form-data; name=\"folder\"" + lineBreak
                        + lineBreak + folder + lineBreak;
                os.write(folderPart.getBytes());

                // Field: file (the image bytes)
                String fileHeader = "--" + boundary + lineBreak
                        + "Content-Disposition: form-data; name=\"file\"; filename=\"image.jpg\"" + lineBreak
                        + "Content-Type: image/jpeg" + lineBreak
                        + lineBreak;
                os.write(fileHeader.getBytes());
                os.write(imageBytes);
                os.write(lineBreak.getBytes());

                // Closing boundary
                os.write(("--" + boundary + "--" + lineBreak).getBytes());
                os.flush();
                os.close();

                // Read response
                int responseCode = conn.getResponseCode();
                InputStream responseStream = responseCode == 200
                        ? conn.getInputStream()
                        : conn.getErrorStream();

                BufferedReader reader = new BufferedReader(new InputStreamReader(responseStream));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) response.append(line);
                reader.close();
                conn.disconnect();

                if (responseCode == 200) {
                    JSONObject json = new JSONObject(response.toString());
                    String secureUrl = json.getString("secure_url");
                    mainHandler.post(() -> callback.onSuccess(secureUrl));
                } else {
                    mainHandler.post(() -> callback.onFailure("Upload failed (code " + responseCode + ")"));
                }

            } catch (Exception e) {
                mainHandler.post(() -> callback.onFailure(e.getMessage()));
            }
        });
    }
}
