package com.hudayberdiyev.onlineshop.data.repository;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

public class AuthRepository {
    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    public FirebaseUser getCurrentUser() {
        return auth.getCurrentUser();
    }

    // Вход по Email и паролю
    public void signInWithEmail(String email, String password, Consumer<FirebaseUser> onSuccess, Consumer<String> onError) {
        auth.signInWithEmailAndPassword(email.trim(), password)
                .addOnSuccessListener(authResult -> {
                    FirebaseUser user = authResult.getUser();
                    if (user != null) {
                        saveUserProfile(user, null);
                        onSuccess.accept(user);
                    }
                })
                .addOnFailureListener(e -> onError.accept("Ошибка входа: " + e.getMessage()));
    }

    // Регистрация нового покупателя по Email и паролю
    public void registerWithEmail(String name, String email, String password, Consumer<FirebaseUser> onSuccess, Consumer<String> onError) {
        auth.createUserWithEmailAndPassword(email.trim(), password)
                .addOnSuccessListener(authResult -> {
                    FirebaseUser user = authResult.getUser();
                    if (user != null) {
                        UserProfileChangeRequest updates = new UserProfileChangeRequest.Builder()
                                .setDisplayName(name.trim())
                                .build();
                        user.updateProfile(updates);
                        saveUserProfile(user, name.trim());
                        onSuccess.accept(user);
                    }
                })
                .addOnFailureListener(e -> onError.accept("Ошибка регистрации: " + e.getMessage()));
    }

    private void saveUserProfile(FirebaseUser user, String customName) {
        String displayName = customName != null && !customName.isEmpty()
                ? customName
                : (user.getDisplayName() != null ? user.getDisplayName() : "Покупатель");

        Map<String, Object> profile = new HashMap<>();
        profile.put("name", displayName);
        profile.put("email", user.getEmail() != null ? user.getEmail() : "");
        db.collection("users").document(user.getUid()).set(profile, SetOptions.merge());
    }

    public void checkIsAdmin(String uid, Consumer<Boolean> callback) {
        if (uid == null) {
            callback.accept(false);
            return;
        }
        db.collection("admins").document(uid).get()
                .addOnSuccessListener(doc -> callback.accept(doc.exists()))
                .addOnFailureListener(e -> callback.accept(false));
    }

    public void signOut() {
        auth.signOut();
    }
}