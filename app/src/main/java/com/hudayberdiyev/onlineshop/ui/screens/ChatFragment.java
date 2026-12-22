package com.hudayberdiyev.onlineshop.ui.screens;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.ListenerRegistration;
import com.hudayberdiyev.onlineshop.R;
import com.hudayberdiyev.onlineshop.data.model.ChatMessage;
import com.hudayberdiyev.onlineshop.ui.adapter.ChatAdapter;
import com.hudayberdiyev.onlineshop.ui.viewmodel.ShopViewModel;

public class ChatFragment extends Fragment {
    private static final String ARG_CLIENT_UID = "client_uid";
    private static final String ARG_CLIENT_NAME = "client_name";

    private ListenerRegistration directChatListener;

    public static ChatFragment newInstance(String clientUid, String clientName) {
        ChatFragment f = new ChatFragment();
        Bundle b = new Bundle();
        b.putString(ARG_CLIENT_UID, clientUid);
        b.putString(ARG_CLIENT_NAME, clientName);
        f.setArguments(b);
        return f;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_chat, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        ShopViewModel viewModel = new ViewModelProvider(requireActivity()).get(ShopViewModel.class);
        FirebaseUser user = viewModel.getCurrentUser().getValue();
        if (user == null) return;

        boolean isAdmin = Boolean.TRUE.equals(viewModel.getIsAdmin().getValue());
        String targetClientUid = (getArguments() != null && getArguments().getString(ARG_CLIENT_UID) != null)
                ? getArguments().getString(ARG_CLIENT_UID)
                : user.getUid();

        RecyclerView rv = view.findViewById(R.id.rvChat);
        TextInputEditText etMsg = view.findViewById(R.id.etMessage);
        MaterialButton btnSend = view.findViewById(R.id.btnSendMsg);

        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        ChatAdapter adapter = new ChatAdapter(user.getUid());
        rv.setAdapter(adapter);

        directChatListener = viewModel.getShopRepo().listenChatMessages(targetClientUid, msgs -> {
            adapter.submitList(msgs);
            if (msgs != null && !msgs.isEmpty()) {
                rv.scrollToPosition(msgs.size() - 1);
            }
        });

        btnSend.setOnClickListener(v -> {
            String text = etMsg.getText() != null ? etMsg.getText().toString().trim() : "";
            if (text.isEmpty()) return;

            String role = isAdmin ? "admin" : "client";
            String senderName = isAdmin ? "Поддержка"
                    : (user.getDisplayName() != null && !user.getDisplayName().isEmpty() ? user.getDisplayName() : "Покупатель");
            ChatMessage msg = new ChatMessage(user.getUid(), senderName, role, text, Timestamp.now());

            etMsg.setText("");
            viewModel.getShopRepo().sendChatMessage(targetClientUid, isAdmin ? null : user.getEmail(), msg, null,
                    err -> Toast.makeText(requireContext(), "Ошибка чата: " + err, Toast.LENGTH_LONG).show());
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (directChatListener != null) {
            directChatListener.remove();
        }
    }
}