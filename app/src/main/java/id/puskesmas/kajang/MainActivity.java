package id.puskesmas.kajang;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;

public class MainActivity extends Activity {
    private WebView web;
    private ValueCallback<Uri[]> cb;
    private String camPath;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, 100);
        }
        web = new WebView(this);
        setContentView(web);
        WebSettings ws = web.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setAllowFileAccess(true);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onReceivedError(WebView v, int err, String desc, String url) {
                ubahIpServer();
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> fp, FileChooserParams params) {
                if (cb != null) cb.onReceiveValue(null);
                cb = fp;
                Intent camIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
                try {
                    String ts = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
                    File f = File.createTempFile("ASET_" + ts, ".jpg", getExternalFilesDir(Environment.DIRECTORY_PICTURES));
                    camPath = "file:" + f.getAbsolutePath();
                    camIntent.putExtra(MediaStore.EXTRA_OUTPUT, Uri.fromFile(f));
                } catch (Exception e) {}
                Intent pickIntent = new Intent(Intent.ACTION_GET_CONTENT);
                pickIntent.addCategory(Intent.CATEGORY_OPENABLE);
                pickIntent.setType("image/*");
                Intent chooser = new Intent(Intent.ACTION_CHOOSER);
                chooser.putExtra(Intent.EXTRA_INTENT, pickIntent);
                chooser.putExtra(Intent.EXTRA_INITIAL_INTENTS, new Intent[]{camIntent});
                startActivityForResult(chooser, 1);
                return true;
            }
        });

        SharedPreferences p = getSharedPreferences("srv", MODE_PRIVATE);
        web.loadUrl("http://" + p.getString("ip", "192.168.1.5") + ":8970/aset_keluar");
    }

    private void ubahIpServer() {
        SharedPreferences p = getSharedPreferences("srv", MODE_PRIVATE);
        final EditText et = new EditText(this);
        et.setText(p.getString("ip", "192.168.1.5"));
        new AlertDialog.Builder(this)
            .setTitle("IP Server Laptop")
            .setMessage("Masukkan IP Wi-Fi Laptop Anda:")
            .setView(et)
            .setPositiveButton("Hubungkan", (d, w) -> {
                String ip = et.getText().toString().trim();
                p.edit().putString("ip", ip).apply();
                web.loadUrl("http://" + ip + ":8970/aset_keluar");
            })
            .setCancelable(false).show();
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        if (req == 1 && cb != null) {
            Uri[] out = null;
            if (res == Activity.RESULT_OK) {
                out = (data == null || data.getDataString() == null) ? new Uri[]{Uri.parse(camPath)} : new Uri[]{Uri.parse(data.getDataString())};
            }
            cb.onReceiveValue(out);
            cb = null;
        }
    }
}
