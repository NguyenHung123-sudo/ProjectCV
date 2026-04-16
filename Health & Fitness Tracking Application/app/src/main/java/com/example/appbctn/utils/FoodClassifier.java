package com.example.appbctn.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.util.Log;

import org.tensorflow.lite.Interpreter;
import org.tensorflow.lite.support.common.FileUtil;
import org.tensorflow.lite.support.image.ImageProcessor;
import org.tensorflow.lite.support.image.TensorImage;
import org.tensorflow.lite.support.image.ops.ResizeOp;
import org.tensorflow.lite.support.image.ops.Rot90Op;
import org.tensorflow.lite.support.common.ops.NormalizeOp;
import org.tensorflow.lite.DataType;

import java.io.IOException;
import java.nio.MappedByteBuffer;
import java.util.List;

public class FoodClassifier {
    private Context context;
    private Interpreter interpreter;
    private List<String> labels;
    private boolean isModelLoaded = false;
    private int imageSizeX = 192; // Mô hình AIY Food đòi hỏi 192x192
    private int imageSizeY = 192;

    public FoodClassifier(Context context) {
        this.context = context;
        try {
            MappedByteBuffer tfliteModel = FileUtil.loadMappedFile(context, "food_model.tflite");
            Interpreter.Options options = new Interpreter.Options();
            options.setNumThreads(4);
            interpreter = new Interpreter(tfliteModel, options);
            labels = FileUtil.loadLabels(context, "labels_food.csv"); // Đọc file từ điển 2024 món ăn
            isModelLoaded = true;
            Log.d("FoodClassifier", "Mô hình TFLite đã được nạp thành công.");
        } catch (IOException e) {
            Log.e("FoodClassifier", "Không tìm thấy food_model.tflite hoặc labels.txt trong assets. Chạy chế độ Demo.", e);
            isModelLoaded = false;
        }
    }

    public static class Result {
        public String label;
        public float probability;
        public Result(String label, float probability) {
            this.label = label;
            this.probability = probability;
        }
    }

    // Hàm gọi từ chụp tĩnh (Tương thích mã cũ)
    public String classify(Bitmap bitmap) {
        Result r = classifyRealTime(bitmap, 0);
        return r != null ? r.label : "Không nhận diện được";
    }

    // Hàm nhận diện quét thời gian thực (hỗ trợ quay ảnh của CameraX)
    public Result classifyRealTime(Bitmap bitmap, int rotationDegrees) {
        if (!isModelLoaded || interpreter == null || labels == null || labels.isEmpty()) {
            // Chạy Dummy nếu người dùng chưa copy model thật vào thư mục assets
            String[] mockFoods = {"Cơm sườn", "Phở bò", "Salad", "Bún chả", "Gà rán"};
            int idx = (int)(Math.random() * mockFoods.length);
            return new Result(mockFoods[idx], (float)Math.random());
        }

        try {
            DataType imageDataType = interpreter.getInputTensor(0).dataType();
            int numRotation = rotationDegrees / 90;

            // Xử lý luồng hình ảnh: xoay góc trước, rồi thu nhỏ đúng theo TFLite
            ImageProcessor.Builder builder = new ImageProcessor.Builder()
                    .add(new Rot90Op(numRotation))
                    .add(new ResizeOp(imageSizeX, imageSizeY, ResizeOp.ResizeMethod.BILINEAR));

            // CHỈ chuẩn hóa [0..1] NẾU mô hình dùng kiểu FLOAT32. 
            // Nếu là UINT8 (tức model Quantized), pixel có giá trị 0-255 thì không được thực hiện hàm này gán trị về 0
            if (imageDataType == DataType.FLOAT32) {
                builder.add(new NormalizeOp(0.0f, 255.0f));
            }

            ImageProcessor imageProcessor = builder.build();

            TensorImage tensorImage = new TensorImage(imageDataType);
            tensorImage.load(bitmap);
            tensorImage = imageProcessor.process(tensorImage);

            // Chuẩn bị đầu ra
            int probabilityTensorIndex = 0;
            int[] probabilityShape = interpreter.getOutputTensor(probabilityTensorIndex).shape();
            DataType probabilityDataType = interpreter.getOutputTensor(probabilityTensorIndex).dataType();

            org.tensorflow.lite.support.tensorbuffer.TensorBuffer outputProbabilityBuffer =
                    org.tensorflow.lite.support.tensorbuffer.TensorBuffer.createFixedSize(probabilityShape, probabilityDataType);

            // Chạy model (Inference)
            interpreter.run(tensorImage.getBuffer(), outputProbabilityBuffer.getBuffer());

            // Tùy mô hình (Quantized hay Float) mảng trả về có thể khác nhau,
            // dùng getFloatArray() để tự convert về Float
            float[] results = outputProbabilityBuffer.getFloatArray();
            
            // Tìm label có xác suất cao nhất
            int maxIdx = 0;
            float maxProb = -1;
            for (int i = 0; i < results.length; i++) {
                // Nếu Output là UINT8 (Quantized), kết quả [0..255] nên chia để ra %
                float prob = (probabilityDataType == DataType.UINT8) ? (results[i] / 255.0f) : results[i];
                if (prob > maxProb) {
                    maxProb = prob;
                    maxIdx = i;
                }
            }

            if (maxIdx >= 0 && maxIdx < labels.size()) {
                String rawStr = labels.get(maxIdx);
                // Vì file csv có dạng "606,Pho" nên ta phải tách chuỗi ra
                String foodName = rawStr.contains(",") ? rawStr.substring(rawStr.indexOf(",") + 1) : rawStr;
                return new Result(foodName, maxProb);
            }
        } catch (Exception e) {
            Log.e("FoodClassifier", "Lỗi trong quá trình suy luận AI: " + e.getMessage());
        }

        return new Result("Không nhận dạng rõ", 0f);
    }

    public void close() {
        if (interpreter != null) {
            interpreter.close();
            interpreter = null;
        }
    }
}
