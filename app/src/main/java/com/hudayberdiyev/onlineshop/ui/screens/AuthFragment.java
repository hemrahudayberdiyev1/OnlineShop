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

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.hudayberdiyev.onlineshop.R;
import com.hudayberdiyev.onlineshop.ui.viewmodel.ShopViewModel;

public class AuthFragment extends Fragment {
    private ShopViewModel viewModel;
    private boolean isRegisterMode = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_auth, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(ShopViewModel.class);

        TextInputLayout tilName = view.findViewById(R.id.tilName);
        TextInputEditText etName = view.findViewById(R.id.etName);
        TextInputEditText etEmail = view.findViewById(R.id.etEmail);
        TextInputEditText etPassword = view.findViewById(R.id.etPassword);
        MaterialButton btnSubmit = view.findViewById(R.id.btnSubmitAuth);
        MaterialButton btnToggle = view.findViewById(R.id.btnToggleMode);
        MaterialButton btnGuest = view.findViewById(R.id.btnGuestMode);

        btnToggle.setOnClickListener(v -> {
            isRegisterMode = !isRegisterMode;
            tilName.setVisibility(isRegisterMode ? View.VISIBLE : View.GONE);
            btnSubmit.setText(isRegisterMode ? "Зарегистрироваться" : "Войти");
            btnToggle.setText(isRegisterMode ? "Уже есть аккаунт? Войти" : "Нет аккаунта? Зарегистрироваться");
        });

        btnSubmit.setOnClickListener(v -> {
            String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
            String pass = etPassword.getText() != null ? etPassword.getText().toString().trim() : "";
            String name = etName.getText() != null ? etName.getText().toString().trim() : "";

            if (email.isEmpty() || pass.length() < 6) {
                Toast.makeText(requireContext(), "Введите email и пароль (минимум 6 символов)", Toast.LENGTH_SHORT).show();
                return;
            }

            btnSubmit.setEnabled(false);
            if (isRegisterMode) {
                viewModel.getAuthRepo().registerWithEmail(name, email, pass,
                        user -> viewModel.refreshAuthState(),
                        err -> {
                            btnSubmit.setEnabled(true);
                            Toast.makeText(requireContext(), err, Toast.LENGTH_LONG).show();
                        });
            } else {
                viewModel.getAuthRepo().signInWithEmail(email, pass,
                        user -> viewModel.refreshAuthState(),
                        err -> {
                            btnSubmit.setEnabled(true);
                            Toast.makeText(requireContext(), err, Toast.LENGTH_LONG).show();
                        });
            }
        });

        btnGuest.setOnClickListener(v -> viewModel.enterGuestMode());
    }
}