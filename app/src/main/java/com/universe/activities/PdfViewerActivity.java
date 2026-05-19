package com.universe.activities;

import android.os.Bundle;
import android.view.View;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.universe.R;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

public class PdfViewerActivity extends AppCompatActivity {

    private WebView webView;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pdf_viewer);

        String pdfUrl = getIntent().getStringExtra("pdfUrl");
        String subject = getIntent().getStringExtra("subject");

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(subject != null ? subject : "PDF Viewer");
        }

        webView = findViewById(R.id.pdfWebView);
        progressBar = findViewById(R.id.pdfProgressBar);

        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setBuiltInZoomControls(true);
        webView.getSettings().setDisplayZoomControls(false);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                progressBar.setVisibility(View.GONE);
                webView.setVisibility(View.VISIBLE);
            }

            @Override
            public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
                Toast.makeText(PdfViewerActivity.this, "Error loading PDF: " + description, Toast.LENGTH_SHORT).show();
            }
        });

        // Use Google Docs viewer to render the PDF
        try {
            String encodedUrl = URLEncoder.encode(pdfUrl, "UTF-8");
            webView.loadUrl("https://docs.google.com/gview?embedded=true&url=" + encodedUrl);
        } catch (UnsupportedEncodingException e) {
            e.printStackTrace();
            Toast.makeText(this, "Error encoding URL", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
