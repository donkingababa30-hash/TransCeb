package com.example.transceb;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class OtpVerificationActivity extends AppCompatActivity {

    private EditText txtOtpCode;
    private String userEmail = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_otp_verification);

        if (getIntent() != null && getIntent().hasExtra("email")) {
            userEmail = getIntent().getStringExtra("email");
        }

        ImageButton btnBackToolbar = findViewById(R.id.btnBackToolbar);
        ImageButton btnHomeToolbar = findViewById(R.id.btnHomeToolbar);

        txtOtpCode = findViewById(R.id.txtOtpCode);
        Button btnVerifyOtp = findViewById(R.id.btnVerifyOtp);
        TextView btnBackToForgotPassword = findViewById(R.id.btnBackToForgotPassword);

        if (btnBackToolbar != null) {
            btnBackToolbar.setOnClickListener(v -> finish());
        }

        if (btnHomeToolbar != null) {
            btnHomeToolbar.setOnClickListener(v -> finish());
        }

        if (btnVerifyOtp != null) {
            btnVerifyOtp.setOnClickListener(v -> verifyOtp());
        }

        if (btnBackToForgotPassword != null) {
            btnBackToForgotPassword.setOnClickListener(v -> finish());
        }
    }

    private void verifyOtp() {
        String code = txtOtpCode.getText().toString().trim();
        if (code.length() < 4) {
            Toast.makeText(this, "Please enter the verification code sent to your email", Toast.LENGTH_SHORT).show();
            return;
        }

        Toast.makeText(this, "Verification complete!", Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(OtpVerificationActivity.this, HomeActivity.class);
        intent.putExtra("username", !userEmail.isEmpty() ? userEmail : "Commuter");
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
