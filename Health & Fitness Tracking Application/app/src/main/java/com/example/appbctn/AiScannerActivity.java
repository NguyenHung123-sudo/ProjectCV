package com.example.appbctn;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.media.Image;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.appbctn.utils.FoodClassifier;
import com.google.common.util.concurrent.ListenableFuture;

import java.nio.ByteBuffer;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AiScannerActivity extends AppCompatActivity {

    private PreviewView previewView;
    private TextView tvPrediction;
    private ProgressBar progressConfidence;
    private Button btnConfirmFood;

    private ExecutorService cameraExecutor;
    private FoodClassifier foodClassifier;

    private String currentBestPrediction = "";
    private float currentBestConfidence = 0f;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ai_scanner);

        previewView = findViewById(R.id.preview_view);
        tvPrediction = findViewById(R.id.tv_prediction);
        progressConfidence = findViewById(R.id.progress_confidence);
        btnConfirmFood = findViewById(R.id.btn_confirm_food);

        cameraExecutor = Executors.newSingleThreadExecutor();
        foodClassifier = new FoodClassifier(this);

        btnConfirmFood.setOnClickListener(v -> {
            if (!currentBestPrediction.isEmpty()) {
                Intent intent = new Intent();
                intent.putExtra("food_name", currentBestPrediction);
                setResult(RESULT_OK, intent);
                finish();
            }
        });

        if (allPermissionsGranted()) {
            startCamera();
        } else {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, 10);
        }
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(this);

        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();

                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                // Sử dụng ImageAnalysis để nhận khung hình liên tục và suy luận bằng AI
                ImageAnalysis imageAnalyzer = new ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                        .build();

                imageAnalyzer.setAnalyzer(cameraExecutor, this::processImageProxy);

                CameraSelector cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA;
                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageAnalyzer);

            } catch (ExecutionException | InterruptedException e) {
                Toast.makeText(this, "Lỗi khởi tạo camera AI", Toast.LENGTH_SHORT).show();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    @SuppressLint("UnsafeOptInUsageError")
    private void processImageProxy(ImageProxy imageProxy) {
        int rotationDegrees = imageProxy.getImageInfo().getRotationDegrees();
        
        Bitmap bitmap = toBitmap(imageProxy);
        if (bitmap != null) {
            // Lấy kết quả từ mô hình AI (nhận diện liên tục mỗi khung hình)
            FoodClassifier.Result result = foodClassifier.classifyRealTime(bitmap, rotationDegrees);

            runOnUiThread(() -> {
                if (result != null && result.probability > 0.1f) {
                    currentBestPrediction = result.label;
                    currentBestConfidence = result.probability;
                    
                    tvPrediction.setText(result.label);
                    progressConfidence.setProgress((int) (result.probability * 100));
                    
                    if (result.probability > 0.4f) { // Ngưỡng nhận diện đủ tự tin
                        btnConfirmFood.setEnabled(true);
                        btnConfirmFood.setText("Xác nhận (" + (int)(result.probability * 100) + "%)");
                    } else {
                        btnConfirmFood.setEnabled(false);
                        btnConfirmFood.setText("Đưa camera lại gần...");
                    }
                } else {
                    currentBestPrediction = "";
                    tvPrediction.setText("Đang tìm kiếm...");
                    progressConfidence.setProgress(0);
                    btnConfirmFood.setEnabled(false);
                    btnConfirmFood.setText("Đưa camera lại gần...");
                }
            });
        }
        imageProxy.close();
    }

    private Bitmap toBitmap(ImageProxy imageProxy) {
        if (imageProxy.getFormat() != ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888) {
            return null; // Trả về null nếu định dạng không khớp
        }
        ByteBuffer buffer = imageProxy.getPlanes()[0].getBuffer();
        buffer.rewind();
        int width = imageProxy.getWidth();
        int height = imageProxy.getHeight();
        try {
            Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            bitmap.copyPixelsFromBuffer(buffer);
            return bitmap;
        } catch (Exception e) {
            return null;
        }
    }

    private boolean allPermissionsGranted() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 10) {
            if (allPermissionsGranted()) {
                startCamera();
            } else {
                Toast.makeText(this, "Cần cấp quyền Camera để dùng AI Scanner", Toast.LENGTH_SHORT).show();
                finish();
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (foodClassifier != null) {
            foodClassifier.close();
        }
        cameraExecutor.shutdown();
    }
}
