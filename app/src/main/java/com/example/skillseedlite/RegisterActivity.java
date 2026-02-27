package com.example.skillseedlite;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.skillseedlite.repository.FirebaseUserRepository;

public class RegisterActivity extends AppCompatActivity {

    private EditText etUsername, etPassword, etAddress, etPhone;
    private RadioGroup rgGender;
    private Button btnRegister;
    private FirebaseUserRepository dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // ✅ Apply saved language before UI loads
        applySavedLanguage();

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        dbHelper = new FirebaseUserRepository();

        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        etAddress = findViewById(R.id.etAddress);
        etPhone = findViewById(R.id.etPhone);
        rgGender = findViewById(R.id.rgGender);
        btnRegister = findViewById(R.id.btnRegister);

        btnRegister.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                registerUser();
            }
        });
    }

    private void registerUser() {
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        String address = etAddress.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();

        int selectedGenderId = rgGender.getCheckedRadioButtonId();
        RadioButton selectedGenderButton = findViewById(selectedGenderId);
        String gender = (selectedGenderButton != null) ? selectedGenderButton.getText().toString() : "";

        if (username.isEmpty() || password.isEmpty() || gender.isEmpty() || address.isEmpty() || phone.isEmpty()) {
            Toast.makeText(this, getString(R.string.fill_all_fields), Toast.LENGTH_SHORT).show();
            return;
        }

        dbHelper.addUser(username, password, gender, address, phone, success -> {
            if (success) {
                Toast.makeText(this, getString(R.string.registration_success), Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(RegisterActivity.this, LoginActivity.class);
                startActivity(intent);
                finish();
            } else {
                Toast.makeText(this, getString(R.string.registration_failed), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void applySavedLanguage() {
        SharedPreferences prefs = getSharedPreferences("AppPrefs", MODE_PRIVATE);
        String lang = prefs.getString("language", "en"); // default English
        LocaleHelper.setLocale(this, lang);
    }
}
