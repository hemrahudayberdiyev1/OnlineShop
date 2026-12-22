package com.hudayberdiyev.onlineshop.ui.adapter;

import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.hudayberdiyev.onlineshop.R;
import com.hudayberdiyev.onlineshop.data.model.ChatMessage;

import java.util.Objects;

public class ChatAdapter extends ListAdapter<ChatMessage, ChatAdapter.VH> {
    private final String currentUid;

    public ChatAdapter(String currentUid) {
        super(DIFF_CALLBACK);
        this.currentUid = currentUid;
    }

    private static final DiffUtil.ItemCallback<ChatMessage> DIFF_CALLBACK = new DiffUtil.ItemCallback<ChatMessage>() {
        @Override
        public boolean areItemsTheSame(@NonNull ChatMessage o, @NonNull ChatMessage n) {
            return Objects.equals(o.getId(), n.getId());
        }

        @Override
        public boolean areContentsTheSame(@NonNull ChatMessage o, @NonNull ChatMessage n) {
            return Objects.equals(o.getText(), n.getText());
        }
    };

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chat_message, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        ChatMessage m = getItem(position);
        h.tvSender.setText(m.getSenderName());
        h.tvText.setText(m.getText());
        boolean isMine = Objects.equals(currentUid, m.getSenderUid());
        h.container.setGravity(isMine ? Gravity.END : Gravity.START);
    }

    static class VH extends RecyclerView.ViewHolder {
        LinearLayout container;
        TextView tvSender, tvText;

        VH(@NonNull View v) {
            super(v);
            container = v.findViewById(R.id.msgContainer);
            tvSender = v.findViewById(R.id.tvMsgSender);
            tvText = v.findViewById(R.id.tvMsgText);
        }
    }
}