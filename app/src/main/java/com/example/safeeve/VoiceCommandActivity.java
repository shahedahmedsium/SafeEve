package com.example.safeeve;

import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;

public class VoiceCommandActivity extends AppCompatActivity implements RecognitionListener {

    private SpeechRecognizer speechRecognizer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
        speechRecognizer.setRecognitionListener(this);

        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, this.getPackageName());
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);

        speechRecognizer.startListening(intent);
    }

    @Override
    public void onReadyForSpeech(Bundle params) {
        Toast.makeText(this, "Listening for commands...", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onBeginningOfSpeech() {}

    @Override
    public void onRmsChanged(float rmsdB) {}

    @Override
    public void onBufferReceived(byte[] buffer) {}

    @Override
    public void onEndOfSpeech() {}

    @Override
    public void onError(int error) {
        String message = "Error: " + error;
        switch (error) {
            case SpeechRecognizer.ERROR_AUDIO:
                message = "Audio recording error.";
                break;
            case SpeechRecognizer.ERROR_NETWORK_TIMEOUT:
            case SpeechRecognizer.ERROR_NETWORK:
                message = "Network error. Please check your connection.";
                break;
            case SpeechRecognizer.ERROR_NO_MATCH:
                message = "No voice command detected. Try again.";
                break;
        }
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        finish();
    }

    @Override
    public void onResults(Bundle results) {
        ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (matches != null && !matches.isEmpty()) {
            String command = matches.get(0).toLowerCase();
            processCommand(command);
        } else {
            Toast.makeText(this, "No command detected.", Toast.LENGTH_LONG).show();
            finish();
        }
    }

    @Override
    public void onPartialResults(Bundle partialResults) {}

    @Override
    public void onEvent(int eventType, Bundle params) {}

    private void processCommand(String command) {
        if (command.contains("send feedback")) {
            startActivity(new Intent(this, SendFeedBackActivity.class));
            Toast.makeText(this, "Opening Send Feedback...", Toast.LENGTH_SHORT).show();
        } else if (command.contains("report issue")) {
            startActivity(new Intent(this, ReportIssueActivity.class));
            Toast.makeText(this, "Opening Report Issue...", Toast.LENGTH_SHORT).show();
        } else if (command.contains("safety check-in") || command.contains("safety check in")) {
            startActivity(new Intent(this, SafetyCheckInActivity.class));
            Toast.makeText(this, "Performing Safety Check-in...", Toast.LENGTH_SHORT).show();
        } else if (command.contains("safe and danger zone") || command.contains("safe danger zone")) {
            startActivity(new Intent(this, SafeDengerZoneActivity.class));
            Toast.makeText(this, "Opening Safe and Danger Zones...", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Command not recognized: " + command, Toast.LENGTH_LONG).show();
        }
        finish();
    }

    @Override
    protected void onDestroy() {
        if (speechRecognizer != null) {
            speechRecognizer.destroy();
        }
        super.onDestroy();
    }
}