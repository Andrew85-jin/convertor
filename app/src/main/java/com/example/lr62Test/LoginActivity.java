package com.example.lr62Test;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.gms.auth.api.signin.*;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.*;

public class LoginActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private GoogleSignInClient mGoogleSignInClient;

    private ActivityResultLauncher<Intent> googleSignInLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        mAuth = FirebaseAuth.getInstance();

        Button btnGoogle = findViewById(R.id.btnGoogle);
        Button btnGitHub = findViewById(R.id.btnGitHub);


        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();
        mGoogleSignInClient = GoogleSignIn.getClient(this, gso);

        googleSignInLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    Intent data = result.getData();
                    if (data != null) {
                        Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
                        try {
                            GoogleSignInAccount account = task.getResult(ApiException.class);
                            if (account != null && account.getIdToken() != null) {
                                firebaseAuthWithGoogle(account.getIdToken(), account);
                            } else {
                                Toast.makeText(this, "Google Sign-In ошибка: токен пустой", Toast.LENGTH_SHORT).show();
                            }
                        } catch (ApiException e) {
                            Toast.makeText(this, "Google Sign-In ошибка: " + e.getStatusCode(), Toast.LENGTH_SHORT).show();
                        }
                    }
                });

        btnGoogle.setOnClickListener(v -> signInGoogle());
        btnGitHub.setOnClickListener(v -> signInGitHub());
    }

    @Override
    protected void onStart() {
        super.onStart();

        if (FirebaseAuth.getInstance().getCurrentUser() != null) {

            Intent intent = new Intent(this, MainActivity.class);
            startActivity(intent);
            finish();
        }
    }

    private void signInGoogle() {
        Intent signInIntent = mGoogleSignInClient.getSignInIntent();
        googleSignInLauncher.launch(signInIntent);
    }

    private void firebaseAuthWithGoogle(String idToken, @Nullable GoogleSignInAccount account) {
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        mAuth.signInWithCredential(credential).addOnCompleteListener(this, task -> {
            if (task.isSuccessful()) {
                FirebaseUser user = mAuth.getCurrentUser();
                String email = (user != null && user.getEmail() != null) ? user.getEmail() : "Email пустой";
                Toast.makeText(this, "Вход через Google: " + email, Toast.LENGTH_SHORT).show();
                startActivity(new Intent(this, MainActivity.class));
                finish();
            } else {
                Toast.makeText(this, "Firebase Auth ошибка", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void signInGitHub() {
        Log.d("GitHubAuth", "===== НАЧАЛО АВТОРИЗАЦИИ GITHUB =====");
        Log.d("GitHubAuth", "Firebase User: " + (mAuth.getCurrentUser() != null ? "Залогинен" : "Не залогинен"));

        OAuthProvider.Builder provider = OAuthProvider.newBuilder("github.com");

        Log.d("GitHubAuth", "Провайдер создан: github.com");

        // Проверяем pending результат
        Task<AuthResult> pendingResultTask = mAuth.getPendingAuthResult();
        if (pendingResultTask != null) {
            Log.d("GitHubAuth", "!!! Найден PENDING результат !!!");
            pendingResultTask
                    .addOnSuccessListener(authResult -> {
                        Log.d("GitHubAuth", "✅ SUCCESS через pending");
                        handleGitHubSuccess(authResult);
                    })
                    .addOnFailureListener(e -> {
                        Log.e("GitHubAuth", "❌ FAILURE через pending");
                        handleGitHubError(e);
                    });
        } else {
            Log.d("GitHubAuth", "Pending результата нет, запускаем новую авторизацию...");

            mAuth.startActivityForSignInWithProvider(this, provider.build())
                    .addOnSuccessListener(authResult -> {
                        Log.d("GitHubAuth", "✅ SUCCESS");
                        handleGitHubSuccess(authResult);
                    })
                    .addOnFailureListener(e -> {
                        Log.e("GitHubAuth", "❌ FAILURE");
                        handleGitHubError(e);
                    });
        }
    }

    private void handleGitHubSuccess(@NonNull AuthResult authResult) {
        Log.d("GitHubAuth", "=== handleGitHubSuccess вызван ===");
        FirebaseUser user = authResult.getUser();

        if (user != null) {
            Log.d("GitHubAuth", "✅ User UID: " + user.getUid());
            Log.d("GitHubAuth", "✅ Email: " + user.getEmail());
            Log.d("GitHubAuth", "✅ Display Name: " + user.getDisplayName());
            Log.d("GitHubAuth", "✅ Provider: " + user.getProviderId());

            String email = user.getEmail() != null ? user.getEmail() : "Email отсутствует";
            Toast.makeText(this, "Успех! GitHub: " + email, Toast.LENGTH_SHORT).show();

            startActivity(new Intent(this, MainActivity.class));
            finish();
        } else {
            Log.e("GitHubAuth", "❌ User == NULL после успешной авторизации!");
            Toast.makeText(this, "Ошибка: пользователь null", Toast.LENGTH_SHORT).show();
        }
    }

    private void handleGitHubError(@NonNull Exception e) {
        Log.e("GitHubAuth", "=== handleGitHubError вызван ===");
        Log.e("GitHubAuth", "❌ Класс ошибки: " + e.getClass().getName());
        Log.e("GitHubAuth", "❌ Сообщение: " + e.getMessage());
        Log.e("GitHubAuth", "❌ Локализованное сообщение: " + e.getLocalizedMessage());

        // Полный stack trace
        e.printStackTrace();

        // Разбор ошибок
        String errorMsg = "Неизвестная ошибка GitHub";

        if (e.getMessage() != null) {
            String msg = e.getMessage().toLowerCase();

            if (msg.contains("developer_error") || msg.contains("10")) {
                errorMsg = "DEVELOPER_ERROR: Проверь SHA-1 в Firebase";
                Log.e("GitHubAuth", ">>> SHA-1 не совпадает или отсутствует!");
            } else if (msg.contains("network") || msg.contains("timeout")) {
                errorMsg = "Проблема с интернетом";
            } else if (msg.contains("internal error") || msg.contains("failed to generate")) {
                errorMsg = "Internal Error: неправильные Client ID/Secret в Firebase";
                Log.e("GitHubAuth", ">>> Проверь Client ID и Client Secret в Firebase Console!");
            } else if (msg.contains("invalid_client")) {
                errorMsg = "Invalid Client: неправильный Client ID";
            } else if (msg.contains("redirect_uri_mismatch")) {
                errorMsg = "Callback URL не совпадает";
                Log.e("GitHubAuth", ">>> Проверь Authorization callback URL в GitHub OAuth App!");
            } else {
                errorMsg = e.getMessage();
            }
        }

        Log.e("GitHubAuth", ">>> Итоговое сообщение: " + errorMsg);
        Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show();
    }

}