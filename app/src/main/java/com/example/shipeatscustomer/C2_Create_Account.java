package com.example.shipeatscustomer;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.Map;

public class C2_Create_Account extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;
    private TextInputEditText fullNameEditText, emailEditText, dobEditText, phoneEditText, passwordEditText, reenterPasswordEditText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_c2_create_account);

        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance().getReference();

        fullNameEditText = findViewById(R.id.full_name);
        emailEditText = findViewById(R.id.email_address);
        dobEditText = findViewById(R.id.date_of_birth);
        phoneEditText = findViewById(R.id.phone);
        passwordEditText = findViewById(R.id.new_password);
        reenterPasswordEditText = findViewById(R.id.reenter_password);

        findViewById(R.id.create_account_button).setOnClickListener(v -> createAccount());
        findViewById(R.id.login_option).setOnClickListener(v -> finish());
    }

    private void createAccount() {
        String fullName = fullNameEditText.getText().toString().trim();
        String email = emailEditText.getText().toString().trim();
        String dob = dobEditText.getText().toString().trim();
        String phone = phoneEditText.getText().toString().trim();
        String password = passwordEditText.getText().toString().trim();
        String reenter = reenterPasswordEditText.getText().toString().trim();

        // Validate required fields
        if (TextUtils.isEmpty(fullName) || TextUtils.isEmpty(email) || TextUtils.isEmpty(password) || TextUtils.isEmpty(phone)) {
            Toast.makeText(this, "Please fill all required fields", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!password.equals(reenter)) {
            reenterPasswordEditText.setError("Passwords do not match");
            return;
        }

        mAuth.createUserWithEmailAndPassword(email, password).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                String userId = mAuth.getCurrentUser().getUid();

                // All accounts created here are Guests (Users)
                DatabaseReference userRef = mDatabase.child("Users").child(userId);

                Map<String, Object> userData = new HashMap<>();
                userData.put("fullName", fullName);
                userData.put("email", email);
                userData.put("dob", dob);
                userData.put("phone", phone);
                userData.put("role", "Guest");

                userRef.setValue(userData).addOnCompleteListener(dbTask -> {
                    if (dbTask.isSuccessful()) {
                        Toast.makeText(this, "Account created successfully!", Toast.LENGTH_SHORT).show();
                        mAuth.signOut();
                        finish(); // Go back to MainActivity
                    } else {
                        Toast.makeText(this, "Database error: " + dbTask.getException().getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
            } else {
                Toast.makeText(this, "Registration Error: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }
}
