package com.example.appbctn;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.appbctn.api.GeminiApiService;
import com.example.appbctn.database.AppDatabase;
import com.example.appbctn.model.ChatMessage;
import com.example.appbctn.model.GeminiRequest;
import com.example.appbctn.model.GeminiResponse;
import com.example.appbctn.model.User;
import com.example.appbctn.utils.AppExecutors;
import com.example.appbctn.utils.DateUtils;
import com.example.appbctn.utils.HealthCalculator;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class AiChatActivity extends AppCompatActivity {

    private static final String GEMINI_BASE_URL = "https://generativelanguage.googleapis.com/";
    // ⚠️ Thay YOUR_GEMINI_API_KEY bằng API Key thật từ https://aistudio.google.com/app/apikey
    private static final String GEMINI_API_KEY = "AIzaSyDuErnZfjhb0eYWzxPShLDm3sv83X4VNYk";

    private RecyclerView rvChatMessages;
    private ChatAdapter chatAdapter;
    private final List<ChatMessage> displayMessages = new ArrayList<>();

    private TextInputEditText etChatInput;
    private FloatingActionButton btnSend;
    private LinearLayout llTyping;
    private ImageView btnBack, btnClearChat;
    private LinearLayout llSuggestions;

    private GeminiApiService geminiApi;
    private AppDatabase db;
    private User currentUser;

    // Lịch sử chat gửi lên Gemini (để duy trì context)
    private final List<GeminiRequest.Content> chatHistory = new ArrayList<>();

    // System prompt cá nhân hoá (gắn vào đầu mỗi session)
    private String systemPrompt = "";
    private int retryCount = 0;
    private static final int MAX_RETRY = 2;

    private static final String[] QUICK_SUGGESTIONS = {
        "🍽️ Hôm nay nên ăn gì?",
        "💪 Thực đơn tăng cơ",
        "🥗 Giảm cân hiệu quả",
        "⚡ Thực phẩm tăng năng lượng",
        "🛡️ Thực phẩm tăng miễn dịch",
        "🍳 Bữa sáng lành mạnh",
        "🌙 Ăn tối nhẹ nhàng",
        "💧 Uống nước đúng cách"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ai_chat);

        initViews();
        setupGeminiApi();
        loadUserDataAndInitChat();
    }

    private void initViews() {
        rvChatMessages = findViewById(R.id.rv_chat_messages);
        etChatInput    = findViewById(R.id.et_chat_input);
        btnSend        = findViewById(R.id.btn_send);
        llTyping       = findViewById(R.id.ll_typing);
        btnBack        = findViewById(R.id.btn_back_chat);
        btnClearChat   = findViewById(R.id.btn_clear_chat);
        llSuggestions  = findViewById(R.id.ll_suggestions);

        // Setup RecyclerView
        chatAdapter = new ChatAdapter(displayMessages);
        rvChatMessages.setLayoutManager(new LinearLayoutManager(this));
        rvChatMessages.setAdapter(chatAdapter);

        btnBack.setOnClickListener(v -> finish());

        btnClearChat.setOnClickListener(v -> {
            chatHistory.clear();
            displayMessages.clear();
            chatAdapter.notifyDataSetChanged();
            chatHistory.add(new GeminiRequest.Content("user", systemPrompt));
            chatHistory.add(new GeminiRequest.Content("model",
                    "Xin chào! Tôi là AI Dinh dưỡng của HealthTrack. Tôi đã được cá nhân hoá dựa trên hồ sơ sức khoẻ của bạn. Hãy hỏi tôi bất cứ điều gì về dinh dưỡng và sức khoẻ nhé! 🌿"));
            addAiMessage("Cuộc trò chuyện đã được xoá. Xin chào lần nữa! Tôi là AI Dinh dưỡng của bạn 🌿");
        });

        btnSend.setOnClickListener(v -> sendMessage());

        etChatInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND ||
                (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_DOWN)) {
                sendMessage();
                return true;
            }
            return false;
        });

        setupQuickSuggestions();
    }

    private void setupGeminiApi() {
        // Thêm timeout để tránh lỗi 503 do server chờ quá lâu
        OkHttpClient okHttpClient = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(GEMINI_BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build();
        geminiApi = retrofit.create(GeminiApiService.class);
    }

    private void loadUserDataAndInitChat() {
        db = AppDatabase.getInstance(this);
        AppExecutors.getInstance().diskIO().execute(() -> {
            currentUser = db.userDao().getUser();
            if (currentUser == null) {
                AppExecutors.getInstance().mainThread().execute(() ->
                    addAiMessage("Xin chào! Tôi là AI Dinh dưỡng của HealthTrack 🌿\nHãy hoàn thành hồ sơ sức khoẻ để tôi tư vấn chính xác hơn!"));
                return;
            }

            // Lấy dữ liệu ăn uống hôm nay
            String today = DateUtils.today();
            float eatenToday    = db.mealLogDao().getTotalCaloriesByDateSync(today);
            float proteinToday  = db.mealLogDao().getTotalProteinByDateSync(today);
            float carbsToday    = db.mealLogDao().getTotalCarbsByDateSync(today);
            float fatToday      = db.mealLogDao().getTotalFatByDateSync(today);
            int waterToday      = db.waterLogDao().getTotalWaterByDateSync(today);
            float bmi           = HealthCalculator.calculateBMI(currentUser.weight, currentUser.height);
            float bmr           = HealthCalculator.calculateBMR(currentUser);
            float tdee          = HealthCalculator.calculateTDEE(currentUser);

            // Xây dựng system prompt ngắn gọn để tiết kiệm token (tránh lỗi 429)
            systemPrompt = "NutriAI - chuyên gia dinh dưỡng AI, nói tiếng Việt, dùng emoji." +
                "\nUser: " + currentUser.name +
                ", " + currentUser.age + "t, " +
                (currentUser.gender.equals("male") ? "Nam" : "Nữ") +
                ", " + currentUser.height + "cm/" + currentUser.weight + "kg" +
                ", BMI=" + String.format("%.1f", bmi) +
                ", TDEE=" + String.format("%.0f", tdee) + "kcal" +
                ", Mục tiêu: " + HealthCalculator.getGoalLabel(currentUser.goal) +
                "\nHôm nay ăn: " + String.format("%.0f", eatenToday) + "/" + currentUser.targetCalories + "kcal" +
                ", P=" + String.format("%.0f", proteinToday) + "g" +
                ", C=" + String.format("%.0f", carbsToday) + "g" +
                ", F=" + String.format("%.0f", fatToday) + "g" +
                ", Nước=" + waterToday + "ml." +
                "\nTư vấn ngắn gọn, cá nhân hoá theo dữ liệu trên.";

            // Khởi tạo lịch sử
            chatHistory.add(new GeminiRequest.Content("user", systemPrompt));
            chatHistory.add(new GeminiRequest.Content("model",
                "Xin chào " + currentUser.name + "! Tôi là NutriAI, chuyên gia dinh dưỡng AI của HealthTrack 🌿\n" +
                "Tôi đã xem hồ sơ sức khoẻ của bạn. Hôm nay bạn đã nạp " +
                String.format("%.0f", eatenToday) + "/" + currentUser.targetCalories + " kcal.\n" +
                "Tôi sẵn sàng tư vấn về dinh dưỡng, thực đơn và lối sống lành mạnh cho bạn! 💪"));

            AppExecutors.getInstance().mainThread().execute(() -> {
                addAiMessage("Xin chào " + currentUser.name + "! Tôi là **NutriAI** 🌿\n" +
                    "Hôm nay bạn đã nạp " + String.format("%.0f", eatenToday) + "/" +
                    currentUser.targetCalories + " kcal.\n\n" +
                    "Tôi có thể giúp bạn:\n" +
                    "• 🍽️ Gợi ý món ăn phù hợp\n" +
                    "• 📊 Phân tích dinh dưỡng\n" +
                    "• 💡 Lời khuyên sức khoẻ\n\n" +
                    "Bạn muốn hỏi gì hôm nay?");
            });
        });
    }

    private void setupQuickSuggestions() {
        for (String suggestion : QUICK_SUGGESTIONS) {
            TextView chip = (TextView) LayoutInflater.from(this)
                    .inflate(R.layout.item_chat_suggestion_chip, llSuggestions, false);
            chip.setText(suggestion);
            chip.setOnClickListener(v -> {
                etChatInput.setText(suggestion);
                sendMessage();
            });
            llSuggestions.addView(chip);
        }
    }

    private void sendMessage() {
        if (GEMINI_API_KEY.equals("YOUR_GEMINI_API_KEY") || GEMINI_API_KEY.isEmpty()) {
            addAiMessage("⚠️ **Lỗi: Chưa cấu hình API Key**\n\nĐể sử dụng chat AI, bạn cần:\n1. Truy cập [aistudio.google.com](https://aistudio.google.com/app/apikey) để lấy key miễn phí.\n2. Mở file `AiChatActivity.java` và thay thế `\"YOUR_GEMINI_API_KEY\"` bằng key của bạn.\n\nSau đó hãy thử hỏi lại nhé!");
            return;
        }

        String userText = etChatInput.getText() != null ? etChatInput.getText().toString().trim() : "";
        if (TextUtils.isEmpty(userText)) return;

        etChatInput.setText("");
        addUserMessage(userText);
        showTyping(true);

        // Thêm câu hỏi vào history
        chatHistory.add(new GeminiRequest.Content("user", userText));

        // Giới hạn lịch sử chat: chỉ giữ system prompt (2 tin đầu) + 10 tin gần nhất
        // để tránh request quá lớn gây lỗi 503
        List<GeminiRequest.Content> trimmedHistory = new ArrayList<>();
        if (chatHistory.size() > 12) {
            // Luôn giữ 2 tin đầu (system prompt + greeting)
            trimmedHistory.add(chatHistory.get(0));
            trimmedHistory.add(chatHistory.get(1));
            // Thêm 10 tin nhắn gần nhất
            trimmedHistory.addAll(chatHistory.subList(chatHistory.size() - 10, chatHistory.size()));
        } else {
            trimmedHistory.addAll(chatHistory);
        }

        GeminiRequest request = new GeminiRequest(trimmedHistory);

        retryCount = 0;
        callGeminiApi(request);
    }

    private void callGeminiApi(GeminiRequest request) {
        geminiApi.generateContent(GEMINI_API_KEY, request).enqueue(new Callback<GeminiResponse>() {
            @Override
            public void onResponse(Call<GeminiResponse> call, Response<GeminiResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    showTyping(false);
                    retryCount = 0;
                    String replyText = response.body().getFirstText();
                    if (replyText != null && !replyText.isEmpty()) {
                        chatHistory.add(new GeminiRequest.Content("model", replyText));
                        addAiMessage(replyText);
                    } else {
                        addAiMessage("Xin lỗi, tôi không thể trả lời. Thử hỏi lại nhé! 🙏");
                    }
                } else if ((response.code() == 429 || response.code() == 503) && retryCount < MAX_RETRY) {
                    // Tự động thử lại sau 3 giây khi bị rate limit hoặc server bận
                    retryCount++;
                    new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
                        callGeminiApi(request);
                    }, 3000);
                } else {
                    showTyping(false);
                    retryCount = 0;
                    // Đọc body lỗi thật từ Google để debug chính xác nguyên nhân
                    String rawError = "";
                    try {
                        if (response.errorBody() != null) {
                            rawError = response.errorBody().string();
                        }
                    } catch (Exception e) {
                        rawError = "(không đọc được error body)";
                    }
                    String shortError = rawError.length() > 200 ? rawError.substring(0, 200) + "..." : rawError;
                    addAiMessage("❌ Lỗi " + response.code() + " từ Gemini:\n\n" + shortError +
                        "\n\n💡 Nếu lỗi liên quan đến 'PERMISSION_DENIED' hoặc 'region' → cần bật VPN (server US/SG).\n" +
                        "Nếu lỗi 'RESOURCE_EXHAUSTED' → chờ 1 phút rồi thử lại.");
                }
            }

            @Override
            public void onFailure(Call<GeminiResponse> call, Throwable t) {
                if (retryCount < MAX_RETRY) {
                    retryCount++;
                    new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
                        callGeminiApi(request);
                    }, 3000);
                } else {
                    showTyping(false);
                    retryCount = 0;
                    addAiMessage("❌ Không có kết nối Internet. Vui lòng kiểm tra lại mạng!");
                }
            }
        });
    }

    private void addUserMessage(String text) {
        displayMessages.add(new ChatMessage(text, getCurrentTime(), ChatMessage.TYPE_USER));
        chatAdapter.notifyItemInserted(displayMessages.size() - 1);
        scrollToBottom();
    }

    private void addAiMessage(String text) {
        displayMessages.add(new ChatMessage(text, getCurrentTime(), ChatMessage.TYPE_AI));
        chatAdapter.notifyItemInserted(displayMessages.size() - 1);
        scrollToBottom();
    }

    private void showTyping(boolean show) {
        llTyping.setVisibility(show ? View.VISIBLE : View.GONE);
        if (show) scrollToBottom();
    }

    private void scrollToBottom() {
        if (displayMessages.size() > 0) {
            rvChatMessages.smoothScrollToPosition(displayMessages.size() - 1);
        }
    }

    private String getCurrentTime() {
        return new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
    }
}
