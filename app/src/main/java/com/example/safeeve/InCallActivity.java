package com.example.safeeve;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import androidx.appcompat.app.AppCompatActivity;

public class InCallActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_in_call); // You need to create this layout

        // Automatically end the call after a few seconds
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            finish();
        }, 5000); // 5 seconds
    }
}