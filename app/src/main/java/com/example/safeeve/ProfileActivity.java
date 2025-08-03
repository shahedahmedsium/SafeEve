package com.example.safeeve;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

public class ProfileActivity extends AppCompatActivity {

    private TextView tvUserEmail, tvFullName;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        tvUserEmail = findViewById(R.id.tv_user_email);
        tvFullName = findViewById(R.id.tv_full_name);

        FirebaseUser user = mAuth.getCurrentUser();

        if (user != null) {
            tvUserEmail.setText("Email: " + user.getEmail());
            fetchUserDetailsFromFirestore(user.getUid());
        } else {
            Toast.makeText(this, "User not logged in.", Toast.LENGTH_SHORT).show();
        }
    }

    private void fetchUserDetailsFromFirestore(String userId) {
        DocumentReference docRef = db.collection("users").document(userId);
        docRef.get().addOnSuccessListener(documentSnapshot -> {
            if (documentSnapshot.exists()) {
                String fullName = documentSnapshot.getString("fullName");
                if (fullName != null) {
                    tvFullName.setText("Full Name: " + fullName);
                }
            } else {
                Toast.makeText(this, "No user data found.", Toast.LENGTH_SHORT).show();
            }
        }).addOnFailureListener(e -> {
            Toast.makeText(this, "Failed to load profile data: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        });
    }
}