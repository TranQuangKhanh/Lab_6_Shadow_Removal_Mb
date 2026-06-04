package com.example.shadowremoval;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.*;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import org.opencv.android.OpenCVLoader;

/**
 * MainActivity
 * ─────────────
 * Theo đúng hint của lab:
 *  - Button load: mở thư viện ảnh
 *  - Button g5 (Shadow Removal): xóa bóng đổ bằng OpenCV
 *  - ImageView: hiển thị ảnh gốc và ảnh sau xử lý
 *
 * Các nút g1–g4 là các filter thêm để demo phong phú hơn.
 */
public class MainActivity extends AppCompatActivity {

    private static final int IMAGE_REQUEST  = 1;
    private static final int PERM_REQUEST   = 2;

    // Đúng tên biến như trong hint lab
    Button load, g1, g2, g3, g4, g5;
    ImageView imageView;
    Bitmap gb1; // ảnh gốc đang load

    private TextView tvStatus;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Ánh xạ view — tên biến giống hint lab
        load      = findViewById(R.id.load);
        g1        = findViewById(R.id.g1);
        g2        = findViewById(R.id.g2);
        g3        = findViewById(R.id.g3);
        g4        = findViewById(R.id.g4);
        g5        = findViewById(R.id.g5);
        imageView = findViewById(R.id.image);
        tvStatus  = findViewById(R.id.tv_status);
        progressBar = findViewById(R.id.progress_bar);

        // Khởi tạo OpenCV
        if (!OpenCVLoader.initLocal()) {
            tvStatus.setText("OpenCV load failed!");
            return;
        }
        tvStatus.setText("OpenCV ready. Load an image!");

        // ── Nút Load: mở thư viện ảnh ─────────────────────────
        load.setOnClickListener(v -> {
            requestStoragePermissionIfNeeded();
        });

        // ── g5: Shadow Removal (đúng theo hint lab) ───────────
        g5.setOnClickListener(v -> {
            if (gb1 == null) {
                Toast.makeText(this, "Load an image first!", Toast.LENGTH_SHORT).show();
                return;
            }
            setProcessing(true);
            tvStatus.setText("Removing shadows...");

            ShadowRemoveFilter.getShadowFilteredImage(gb1, bitmap -> {
                imageView.setImageBitmap(bitmap);
                setProcessing(false);
                tvStatus.setText("Shadow removal done ✅");
            });
        });

        // ── g1: Grayscale ──────────────────────────────────────
        g1.setOnClickListener(v -> {
            if (gb1 == null) { Toast.makeText(this,"Load image first!",Toast.LENGTH_SHORT).show(); return; }
            setProcessing(true);
            new Thread(() -> {
                org.opencv.core.Mat mat = new org.opencv.core.Mat();
                org.opencv.android.Utils.bitmapToMat(gb1, mat);
                org.opencv.imgproc.Imgproc.cvtColor(mat, mat, org.opencv.imgproc.Imgproc.COLOR_BGR2GRAY);
                org.opencv.imgproc.Imgproc.cvtColor(mat, mat, org.opencv.imgproc.Imgproc.COLOR_GRAY2BGRA);
                Bitmap out = Bitmap.createBitmap(gb1.getWidth(), gb1.getHeight(), Bitmap.Config.ARGB_8888);
                org.opencv.android.Utils.matToBitmap(mat, out);
                runOnUiThread(() -> { imageView.setImageBitmap(out); setProcessing(false); tvStatus.setText("Grayscale ✅"); });
            }).start();
        });

        // ── g2: Gaussian Blur ──────────────────────────────────
        g2.setOnClickListener(v -> {
            if (gb1 == null) { Toast.makeText(this,"Load image first!",Toast.LENGTH_SHORT).show(); return; }
            setProcessing(true);
            new Thread(() -> {
                org.opencv.core.Mat mat = new org.opencv.core.Mat();
                org.opencv.android.Utils.bitmapToMat(gb1, mat);
                org.opencv.imgproc.Imgproc.GaussianBlur(mat, mat, new org.opencv.core.Size(15, 15), 0);
                Bitmap out = Bitmap.createBitmap(gb1.getWidth(), gb1.getHeight(), Bitmap.Config.ARGB_8888);
                org.opencv.android.Utils.matToBitmap(mat, out);
                runOnUiThread(() -> { imageView.setImageBitmap(out); setProcessing(false); tvStatus.setText("Gaussian Blur ✅"); });
            }).start();
        });

        // ── g3: Edge Detection (Canny) ─────────────────────────
        g3.setOnClickListener(v -> {
            if (gb1 == null) { Toast.makeText(this,"Load image first!",Toast.LENGTH_SHORT).show(); return; }
            setProcessing(true);
            new Thread(() -> {
                org.opencv.core.Mat mat = new org.opencv.core.Mat();
                org.opencv.android.Utils.bitmapToMat(gb1, mat);
                org.opencv.imgproc.Imgproc.cvtColor(mat, mat, org.opencv.imgproc.Imgproc.COLOR_BGRA2GRAY);
                org.opencv.imgproc.Imgproc.Canny(mat, mat, 80, 200);
                org.opencv.imgproc.Imgproc.cvtColor(mat, mat, org.opencv.imgproc.Imgproc.COLOR_GRAY2BGRA);
                Bitmap out = Bitmap.createBitmap(gb1.getWidth(), gb1.getHeight(), Bitmap.Config.ARGB_8888);
                org.opencv.android.Utils.matToBitmap(mat, out);
                runOnUiThread(() -> { imageView.setImageBitmap(out); setProcessing(false); tvStatus.setText("Edge Detection ✅"); });
            }).start();
        });

        // ── g4: Reset về ảnh gốc ──────────────────────────────
        g4.setOnClickListener(v -> {
            if (gb1 == null) { Toast.makeText(this,"Load image first!",Toast.LENGTH_SHORT).show(); return; }
            imageView.setImageBitmap(gb1);
            tvStatus.setText("Original image restored");
        });
    }

    // ── Mở thư viện ảnh ───────────────────────────────────────
    private void openGallery() {
        Intent intent = new Intent();
        intent.setType("image/*");
        intent.setAction(Intent.ACTION_GET_CONTENT);
        startActivityForResult(intent, IMAGE_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        // Đúng theo hint lab
        if (requestCode == IMAGE_REQUEST && resultCode == RESULT_OK) {
            Uri uri = data.getData();
            try {
                gb1 = MediaStore.Images.Media.getBitmap(this.getContentResolver(), uri);
            } catch (Exception e) {
                e.printStackTrace();
            }
            imageView.setImageURI(uri);
            tvStatus.setText("Image loaded. Choose a filter!");
        }
    }

    private void requestStoragePermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Android 13+: dùng READ_MEDIA_IMAGES
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.READ_MEDIA_IMAGES}, PERM_REQUEST);
            } else {
                openGallery();
            }
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, PERM_REQUEST);
            } else {
                openGallery();
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] perms, int[] results) {
        super.onRequestPermissionsResult(req, perms, results);
        if (req == PERM_REQUEST && results.length > 0
                && results[0] == PackageManager.PERMISSION_GRANTED) {
            openGallery();
        }
    }

    private void setProcessing(boolean processing) {
        progressBar.setVisibility(processing ? View.VISIBLE : View.GONE);
        g1.setEnabled(!processing);
        g2.setEnabled(!processing);
        g3.setEnabled(!processing);
        g4.setEnabled(!processing);
        g5.setEnabled(!processing);
        load.setEnabled(!processing);
    }
}
