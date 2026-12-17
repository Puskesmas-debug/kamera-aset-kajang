package id.puskesmas.kajang;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.ViewGroup;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;

public class MainActivity extends Activity {
    private WebView webView;
    private ValueCallback<Uri[]> filePathCallback;
    private static final int REQ_CAMERA_PERM = 101;
    private static final int REQ_FILE_CHOOSER = 102;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_CAMERA_PERM);
            }
        }

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.parseColor("#020813"));

        webView = new WebView(this);
        webView.setBackgroundColor(Color.parseColor("#020813"));
        WebSettings ws = webView.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setAllowFileAccess(true);
        ws.setAllowContentAccess(true);
        ws.setMediaPlaybackRequiresUserGesture(false);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            ws.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        }

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) {
                    Toast.makeText(MainActivity.this, "Gagal terhubung ke laptop. Periksa IP Wi-Fi!", Toast.LENGTH_LONG).show();
                    tampilkanDialogIP();
                }
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(final PermissionRequest request) {
                runOnUiThread(() -> request.grant(request.getResources()));
            }

            @Override
            public boolean onShowFileChooser(WebView wv, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (filePathCallback != null) filePathCallback.onReceiveValue(null);
                filePathCallback = callback;
                Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
                Intent contentSelectionIntent = new Intent(Intent.ACTION_GET_CONTENT);
                contentSelectionIntent.addCategory(Intent.CATEGORY_OPENABLE);
                contentSelectionIntent.setType("image/*");

                Intent chooserIntent = new Intent(Intent.ACTION_CHOOSER);
                chooserIntent.putExtra(Intent.EXTRA_INTENT, contentSelectionIntent);
                chooserIntent.putExtra(Intent.EXTRA_TITLE, "Ambil Foto Barang");
                chooserIntent.putExtra(Intent.EXTRA_INITIAL_INTENTS, new Intent[]{takePictureIntent});
                startActivityForResult(chooserIntent, REQ_FILE_CHOOSER);
                return true;
            }
        });

        root.addView(webView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        Button btnGantiIp = new Button(this);
        btnGantiIp.setText("⚙️ IP");
        btnGantiIp.setTextSize(11);
        btnGantiIp.setBackgroundColor(Color.parseColor("#1E293B"));
        btnGantiIp.setTextColor(Color.WHITE);
        FrameLayout.LayoutParams lpBtn = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpBtn.gravity = Gravity.BOTTOM | Gravity.END;
        lpBtn.setMargins(0, 0, 24, 24);
        btnGantiIp.setOnClickListener(v -> tampilkanDialogIP());
        root.addView(btnGantiIp, lpBtn);

        setContentView(root);

        SharedPreferences prefs = getSharedPreferences("AsetPrefs", MODE_PRIVATE);
        String ipTersimpan = prefs.getString("server_ip", "");
        if (ipTersimpan.isEmpty()) {
            tampilkanDialogIP();
        } else {
            muatHalamanServer(ipTersimpan);
        }
    }

    private void muatHalamanServer(String host) {
        host = host.trim().replace("http://", "").replace("https://", "");
        if (host.endsWith("/")) host = host.substring(0, host.length() - 1);
        String url;
        if (host.contains("lhr.life") || host.contains("trycloudflare")) {
            url = "https://" + host + "/aset_keluar";
        } else if (host.contains(":")) {
            url = "http://" + host + "/aset_keluar";
        } else {
            url = "http://" + host + ":8970/aset_keluar";
        }
        webView.loadUrl(url);
    }

    private void tampilkanDialogIP() {
        SharedPreferences prefs = getSharedPreferences("AsetPrefs", MODE_PRIVATE);
        String ipLama = prefs.getString("server_ip", "192.168.1.48");

        EditText input = new EditText(this);
        input.setText(ipLama);
        input.setHint("Contoh: 192.168.1.48 atau kode.lhr.life");

        new AlertDialog.Builder(this)
                .setTitle("Hubungkan ke Server Laptop")
                .setMessage("Masukkan IP Wi-Fi Laptop (contoh: 192.168.1.48) atau alamat tunnel:")
                .setView(input)
                .setCancelable(false)
                .setPositiveButton("Hubungkan", (dialog, which) -> {
                    String ipBaru = input.getText().toString().trim();
                    prefs.edit().putString("server_ip", ipBaru).apply();
                    muatHalamanServer(ipBaru);
                })
                .show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == REQ_FILE_CHOOSER && filePathCallback != null) {
            Uri[] results = null;
            if (resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
                results = new Uri[]{data.getData()};
            }
            filePathCallback.onReceiveValue(results);
            filePathCallback = null;
        } else {
            super.onActivityResult(requestCode, resultCode, data);
        }
    }
}
