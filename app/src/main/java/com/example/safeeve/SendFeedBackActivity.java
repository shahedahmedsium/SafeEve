package com.example.safeeve;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class SendFeedBackActivity extends AppCompatActivity {

    EditText nameInput, emailInput, messageInput;
    Button submitBtn;
    ProgressBar progressBar;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_send_feed_back);

        // Initialize Firebase instances
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        nameInput = findViewById(R.id.input_name);
        emailInput = findViewById(R.id.input_email);
        messageInput = findViewById(R.id.input_message);
        submitBtn = findViewById(R.id.btn_submit_feedback);
        progressBar = findViewById(R.id.progress_bar_feedback);

        submitBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                String name = nameInput.getText().toString().trim();
                String email = emailInput.getText().toString().trim();
                String message = messageInput.getText().toString().trim();

                if (name.isEmpty() || email.isEmpty() || message.isEmpty()) {
                    Toast.makeText(SendFeedBackActivity.this, "Please fill out all fields", Toast.LENGTH_SHORT).show();
                } else {
                    submitFeedback(name, email, message);
                }
            }
        });
    }

    private void submitFeedback(String name, String email, String message) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "Please log in to submit feedback.", Toast.LENGTH_SHORT).show();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);

        Map<String, Object> feedback = new HashMap<>();
        feedback.put("userId", user.getUid());
        feedback.put("name", name);
        feedback.put("email", email);
        feedback.put("message", message);
        feedback.put("timestamp", System.currentTimeMillis());

        db.collection("feedback").add(feedback)
                .addOnSuccessListener(documentReference -> {
                    Toast.makeText(SendFeedBackActivity.this, "Thank you for your feedback, " + name + "!", Toast.LENGTH_LONG).show();
                    // Clear fields
                    nameInput.setText("");
                    emailInput.setText("");
                    messageInput.setText("");
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(SendFeedBackActivity.this, "Failed to submit feedback: " + e.getMessage(), Toast.LENGTH_LONG).show();
                })
                .addOnCompleteListener(task -> {
                    progressBar.setVisibility(View.GONE);
                });
    }
}