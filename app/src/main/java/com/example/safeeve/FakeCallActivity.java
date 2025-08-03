package com.example.safeeve;

import android.content.Context;
import android.content.Intent;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class FakeCallActivity extends AppCompatActivity {

    private TextView tvCallerName;
    private TextView tvCallerNumber;
    private Button btnAccept, btnDecline;
    private Ringtone ringtone;
    private Vibrator vibrator;
    private Handler handler;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_fake_call);

        // Hide action bar for full-screen effect
        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        tvCallerName = findViewById(R.id.tv_caller_name);
        tvCallerNumber = findViewById(R.id.tv_caller_number);
        btnAccept = findViewById(R.id.btn_accept);
        btnDecline = findViewById(R.id.btn_decline);

        // Set the caller information
        tvCallerName.setText("Mom");
        tvCallerNumber.setText("+8801700000000");

        startRingtoneAndVibration();

        // This is the updated section
        btnAccept.setOnClickListener(v -> {
            Toast.makeText(this, "Call Accepted", Toast.LENGTH_SHORT).show();
            stopRingtoneAndVibration();

            // Launch a new activity to simulate an "in-call" screen
            Intent intent = new Intent(this, InCallActivity.class);
            startActivity(intent);

            finish(); // Close the fake call screen
        });

        btnDecline.setOnClickListener(v -> {
            Toast.makeText(this, "Call Declined", Toast.LENGTH_SHORT).show();
            stopRingtoneAndVibration();
            finish();
        });

        // Automatically decline the call after 30 seconds
        handler = new Handler(Looper.getMainLooper());
        handler.postDelayed(() -> {
            Toast.makeText(this, "Missed Call", Toast.LENGTH_SHORT).show();
            stopRingtoneAndVibration();
            finish();
        }, 30000); // 30 seconds
    }

    private void startRingtoneAndVibration() {
        // Start ringtone
        Uri ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
        ringtone = RingtoneManager.getRingtone(getApplicationContext(), ringtoneUri);
        if (ringtone != null) {
            ringtone.play();
        }

        // Start vibration
        vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        if (vibrator != null && vibrator.hasVibrator()) {
            long[] pattern = {0, 1000, 1000};
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0));
            } else {
                vibrator.vibrate(pattern, 0);
            }
        }
    }

    private void stopRingtoneAndVibration() {
        if (ringtone != null && ringtone.isPlaying()) {
            ringtone.stop();
        }
        if (vibrator != null) {
            vibrator.cancel();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopRingtoneAndVibration();
        if (handler != null) {
            handler.removeCallbacksAndMessages(null);
        }
    }
}