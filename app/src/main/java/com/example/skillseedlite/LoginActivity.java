package com.example.skillseedlite;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.skillseedlite.repository.FirebaseUserRepository;

public class LoginActivity extends AppCompatActivity {

    EditText etUsername, etPassword, etPhoneLogin;
    Button btnLogin;
    TextView tvRegister;
    FirebaseUserRepository db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Apply saved locale BEFORE setting content view
        String langCode = getSharedPreferences("AppPrefs", MODE_PRIVATE)
                .getString("language", "en");
        LocaleHelper.setLocale(this, langCode);

        setContentView(R.layout.activity_login);

        // Get XML fields
        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        etPhoneLogin = findViewById(R.id.etPhoneLogin);  // Matches your XML

        btnLogin = findViewById(R.id.btnLogin);
        tvRegister = findViewById(R.id.tvRegister);

        db = new FirebaseUserRepository();

        btnLogin.setOnClickListener(v -> {

            String username = etUsername.getText().toString().trim();
            String phone = etPhoneLogin.getText().toString().trim();
            String password = etPassword.getText().toString().trim();

            if (username.isEmpty() || phone.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Enter username, phone & password", Toast.LENGTH_SHORT).show();
                return;
            }

            // Check login (username + phone + password)
            db.checkUser(username, phone, password, (validUser, phoneFromDB) -> {
                runOnUiThread(() -> {
                    if (validUser) {

                        Toast.makeText(this, "Login Successful!", Toast.LENGTH_SHORT).show();

                        // Save logged-in user
                        getSharedPreferences("AppPrefs", MODE_PRIVATE)
                                .edit()
                                .putString("currentUsername", username)
                                .putString("currentPhone", phoneFromDB)
                                .apply();

                        // Go to home
                        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
                        intent.putExtra("username", username);
                        intent.putExtra("phone", phoneFromDB);
                        startActivity(intent);
                        finish();

                    } else {
                        Toast.makeText(this, "Login failed. Check details again.", Toast.LENGTH_SHORT).show();
                    }
                });
            });
        });

        tvRegister.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, RegisterActivity.class));
        });
    }
}
