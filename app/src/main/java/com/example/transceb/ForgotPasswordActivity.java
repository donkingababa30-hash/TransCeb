package com.example.transceb;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class ForgotPasswordActivity extends AppCompatActivity {

    private EditText txtForgotEmail;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        ImageButton btnBackToolbar = findViewById(R.id.btnBackToolbar);
        ImageButton btnHomeToolbar = findViewById(R.id.btnHomeToolbar);

        txtForgotEmail = findViewById(R.id.txtForgotEmail);
        Button btnSendOtp = findViewById(R.id.btnSendOtp);
        TextView btnBackToSignIn = findViewById(R.id.btnBackToSignIn);

        if (btnBackToolbar != null) {
            btnBackToolbar.setOnClickListener(v -> finish());
        }

        if (btnHomeToolbar != null) {
            btnHomeToolbar.setOnClickListener(v -> finish());
        }

        if (btnSendOtp != null) {
            btnSendOtp.setOnClickListener(v -> sendOtpCode());
        }

        if (btnBackToSignIn != null) {
            btnBackToSignIn.setOnClickListener(v -> finish());
        }
    }

    private void sendOtpCode() {
        String email = txtForgotEmail.getText().toString().trim();
        if (email.isEmpty()) {
            Toast.makeText(this, "Please enter your email address", Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseAuthManager.resetPasswordWithFirebase(this, email, new FirebaseAuthManager.AuthCallback() {
            @Override
            public void onSuccess(String name, String userEmail) {
                Toast.makeText(ForgotPasswordActivity.this, "Password reset instructions sent to " + userEmail, Toast.LENGTH_LONG).show();
                Intent intent = new Intent(ForgotPasswordActivity.this, OtpVerificationActivity.class);
                intent.putExtra("email", userEmail);
                startActivity(intent);
            }

            @Override
            public void onFailure(String errorMessage) {
                Toast.makeText(ForgotPasswordActivity.this, errorMessage, Toast.LENGTH_SHORT).show();
            }
        });
    }
}
