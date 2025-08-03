package com.example.safeeve;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.*;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import java.io.IOException;

public class ReportIssueActivity extends AppCompatActivity {

    private static final int PICK_IMAGE_REQUEST = 1;

    EditText inputIssue;
    Button btnSubmitIssue, btnAttachPhoto;
    ImageView attachedImagePreview;
    Uri selectedImageUri = null;

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report_issue);

        inputIssue = findViewById(R.id.input_issue);
        btnSubmitIssue = findViewById(R.id.btn_submit_issue);
        btnAttachPhoto = findViewById(R.id.btn_attach_photo);
        attachedImagePreview = findViewById(R.id.image_preview);

        btnAttachPhoto.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                openImageChooser();
            }
        });

        btnSubmitIssue.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                String issue = inputIssue.getText().toString().trim();

                if (issue.isEmpty()) {
                    Toast.makeText(ReportIssueActivity.this, "Please describe the issue.", Toast.LENGTH_SHORT).show();
                } else {
                    if (selectedImageUri != null) {
                        Toast.makeText(ReportIssueActivity.this, "Issue reported with image. Thank you!", Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(ReportIssueActivity.this, "Issue reported without image. Thank you!", Toast.LENGTH_LONG).show();
                    }

                    inputIssue.setText("");
                    attachedImagePreview.setImageDrawable(null);
                    selectedImageUri = null;
                }
            }
        });
    }

    private void openImageChooser() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*");
        startActivityForResult(Intent.createChooser(intent, "Select Image"), PICK_IMAGE_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null && data.getData() != null) {
            selectedImageUri = data.getData();

            try {
                Bitmap bitmap = MediaStore.Images.Media.getBitmap(getContentResolver(), selectedImageUri);
                attachedImagePreview.setImageBitmap(bitmap);
            } catch (IOException e) {
                e.printStackTrace();
                Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show();
            }
        }
    }
}
