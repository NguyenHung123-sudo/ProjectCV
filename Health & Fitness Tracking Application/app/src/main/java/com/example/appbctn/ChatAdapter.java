package com.example.appbctn;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.appbctn.model.ChatMessage;
import java.util.List;

public class ChatAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private final List<ChatMessage> messages;

    public ChatAdapter(List<ChatMessage> messages) {
        this.messages = messages;
    }

    @Override
    public int getItemViewType(int position) {
        return messages.get(position).getType();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == ChatMessage.TYPE_USER) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chat_user, parent, false);
            return new UserViewHolder(view);
        } else {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chat_ai, parent, false);
            return new AiViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        ChatMessage msg = messages.get(position);
        if (holder instanceof UserViewHolder) {
            ((UserViewHolder) holder).bind(msg);
        } else {
            ((AiViewHolder) holder).bind(msg);
        }
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    static class UserViewHolder extends RecyclerView.ViewHolder {
        TextView tvMsg, tvTime;
        UserViewHolder(View v) {
            super(v);
            tvMsg = v.findViewById(R.id.tv_user_message);
            tvTime = v.findViewById(R.id.tv_user_time);
        }
        void bind(ChatMessage msg) {
            tvMsg.setText(msg.getText());
            tvTime.setText(msg.getTime());
        }
    }

    static class AiViewHolder extends RecyclerView.ViewHolder {
        TextView tvMsg, tvTime;
        AiViewHolder(View v) {
            super(v);
            tvMsg = v.findViewById(R.id.tv_ai_message);
            tvTime = v.findViewById(R.id.tv_ai_time);
        }
        void bind(ChatMessage msg) {
            // Xử lý markdown đơn giản như cũ
            tvMsg.setText(msg.getText().replace("**", "").replace("*", "•"));
            tvTime.setText(msg.getTime());
        }
    }
}
