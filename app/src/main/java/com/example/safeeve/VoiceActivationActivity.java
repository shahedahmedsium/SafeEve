package com.example.safeeve;

import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.Locale;

public class VoiceActivationActivity extends AppCompatActivity {

    private static final int SPEECH_REQUEST_CODE = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        startVoiceRecognition();
    }

    private void startVoiceRecognition() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
        );
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Say a feature name (e.g., SOS, Location, Fake Call)");

        try {
            startActivityForResult(intent, SPEECH_REQUEST_CODE);
        } catch (Exception e) {
            Toast.makeText(this, "Your device doesn't support speech input", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == SPEECH_REQUEST_CODE && resultCode == RESULT_OK && data != null) {
            ArrayList<String> results = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (results != null && !results.isEmpty()) {
                String command = results.get(0).toLowerCase();

                if (command.contains("sos")) {
                    startActivity(new Intent(this, SOSActivity.class));
                } else if (command.contains("location") || command.contains("share")) {
                    startActivity(new Intent(this, ShareLocationActivity.class));
                } else if (command.contains("fake")) {
                    startActivity(new Intent(this, FakeCallActivity.class));
                } else if (command.contains("check")) {
                    startActivity(new Intent(this, SafetyCheckInActivity.class));
                } else if (command.contains("zone")) {
                    startActivity(new Intent(this, SafeDengerZoneActivity.class));
                } else if (command.contains("report")) {
                    startActivity(new Intent(this, ReportIssueActivity.class));
                } else if (command.contains("feedback")) {
                    startActivity(new Intent(this, SendFeedBackActivity.class));
                } else {
                    Toast.makeText(this, "Command not recognized: " + command, Toast.LENGTH_LONG).show();
                }

                finish();
            }
        } else {
            Toast.makeText(this, "Voice recognition cancelled", Toast.LENGTH_SHORT).show();
            finish();
        }
    }
}
