package com.example.appbctn.utils;

import android.content.ContentValues;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.widget.Toast;

import com.example.appbctn.database.AppDatabase;
import com.example.appbctn.model.User;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.concurrent.Executors;

public class PdfReportGenerator {
    
    public static void generateAndSave(Context context, User user) {
        Toast.makeText(context, "Đang xử lý dữ liệu báo cáo...", Toast.LENGTH_SHORT).show();
        
        Executors.newSingleThreadExecutor().execute(() -> {
            AppDatabase db = AppDatabase.getInstance(context);
            String sevenDaysAgo = DateUtils.daysAgo(6);
            
            // Lấy dữ liệu thực tế 7 ngày
            int avgSteps7d = db.stepLogDao().getAvgStepsFrom(sevenDaysAgo);
            int avgHeartRate7d = db.heartRateLogDao().getAvgHeartRateFrom(sevenDaysAgo);
            
            PdfDocument document = new PdfDocument();
            PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(595, 842, 1).create(); // A4 size
            PdfDocument.Page page = document.startPage(pageInfo);
            
            Canvas canvas = page.getCanvas();
            Paint paint = new Paint();

            // Lấy dữ liệu cơ bản
            paint.setTextSize(24f);
            paint.setFakeBoldText(true);
            paint.setColor(Color.DKGRAY);
            canvas.drawText("BÁO CÁO Y TẾ - SỨC KHỎE", 140, 80, paint);

            paint.setTextSize(16f);
            paint.setFakeBoldText(false);
            paint.setColor(Color.BLACK);
            int y = 140;
            canvas.drawText("Họ và tên: " + user.name, 50, y, paint); y += 30;
            canvas.drawText("Tuổi: " + user.age + "  -  Giới tính: " + (user.gender != null ? user.gender : "N/A"), 50, y, paint); y += 30;
            canvas.drawText("Chiều cao: " + user.height + " cm  -  Cân nặng: " + user.weight + " kg", 50, y, paint); y += 30;
            
            float bmi = HealthCalculator.calculateBMI(user.weight, user.height);
            canvas.drawText("BMI hiện tại: " + String.format("%.1f", bmi) + " (" + HealthCalculator.getBMIStatus(bmi) + ")", 50, y, paint); y += 50;
            
            paint.setFakeBoldText(true);
            canvas.drawText("Tóm tắt 7 ngày qua (Thực tế từ Đồng hồ & App):", 50, y, paint); y += 30;
            paint.setFakeBoldText(false);
            
            canvas.drawText("- Trung bình calo tiêu thụ: " + user.targetCalories + " kcal/ngày", 50, y, paint); y += 25;
            canvas.drawText("- Lượng nước mục tiêu: " + user.targetWaterMl + " ml/ngày", 50, y, paint); y += 25;
            canvas.drawText("- Hoạt động thể chất: " + HealthCalculator.getActivityLabel(user.activityLevel), 50, y, paint); y += 25;
            
            paint.setColor(Color.parseColor("#E53935")); // Màu Đỏ
            paint.setFakeBoldText(true);
            canvas.drawText("- Nhịp tim theo dõi: " + (avgHeartRate7d > 0 ? avgHeartRate7d + " bpm" : "Chưa có dữ liệu"), 50, y, paint); y += 25;
            
            paint.setColor(Color.parseColor("#00897B")); // Màu Xanh
            canvas.drawText("- Bước chân từ đồng hồ: " + (avgSteps7d > 0 ? String.format("%,d bước/ngày", avgSteps7d) : "Chưa có dữ liệu"), 50, y, paint); y += 40;

            paint.setColor(Color.GRAY);
            paint.setTextSize(12f);
            paint.setFakeBoldText(false);
            canvas.drawText("Được tạo từ ứng dụng APPBCTN ngày " + DateUtils.today(), 50, 800, paint);

            document.finishPage(page);

            String fileName = "BaoCaoYTe_" + user.name.replaceAll("\\s+", "_") + "_" + System.currentTimeMillis() + ".pdf";

            try {
                OutputStream fos;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ContentValues contentValues = new ContentValues();
                    contentValues.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
                    contentValues.put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf");
                    contentValues.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                    
                    Uri fileUri = context.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues);
                    if (fileUri != null) {
                        fos = context.getContentResolver().openOutputStream(fileUri);
                    } else {
                        throw new IOException("Không thể tạo uri MediaStore");
                    }
                } else {
                    File downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                    File file = new File(downloadsDir, fileName);
                    fos = new FileOutputStream(file);
                }

                if (fos != null) {
                    document.writeTo(fos);
                    fos.close();
                    new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                        Toast.makeText(context, "Đã lưu Báo cáo Y tế thành công vào thư mục Downloads!", Toast.LENGTH_LONG).show();
                    });
                }
            } catch (IOException e) {
                e.printStackTrace();
                new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                    Toast.makeText(context, "Lỗi khi lưu PDF: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
            } finally {
                document.close();
            }
        });
    }
}
