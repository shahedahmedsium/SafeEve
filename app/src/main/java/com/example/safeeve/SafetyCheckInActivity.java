package com.example.safeeve;

import android.Manifest;
import android.content.Intent;
import android.content.IntentSender;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.google.android.gms.common.api.ResolvableApiException;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.LocationSettingsRequest;
import com.google.android.gms.location.LocationSettingsResponse;
import com.google.android.gms.location.Priority;
import com.google.android.gms.location.SettingsClient;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.GeoPoint;
import com.google.firebase.firestore.QueryDocumentSnapshot;

public class SafetyCheckInActivity extends AppCompatActivity {

    private static final int LOCATION_PERMISSION_REQUEST_CODE = 100;
    private static final int REQUEST_CHECK_SETTINGS = 101;
    private static final double PROXIMITY_THRESHOLD_METERS = 100.0; // Define a 100-meter radius for a zone

    private FusedLocationProviderClient fusedLocationClient;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    private TextView statusTextView;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_safety_check_in);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        statusTextView = findViewById(R.id.check_in_status_text);
        progressBar = findViewById(R.id.check_in_progress_bar);

        // Start the safety check automatically when the activity is created
        performSafetyCheck();
    }

    private void performSafetyCheck() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            updateStatus("Error: User not logged in.", R.color.red);
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        statusTextView.setText("Checking your location...");

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_PERMISSION_REQUEST_CODE);
            return;
        }

        checkLocationSettingsAndRequestLocation();
    }

    private void checkLocationSettingsAndRequestLocation() {
        LocationRequest locationRequest = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 10000)
                .setMinUpdateIntervalMillis(5000)
                .build();

        LocationSettingsRequest.Builder builder = new LocationSettingsRequest.Builder()
                .addLocationRequest(locationRequest);

        SettingsClient client = LocationServices.getSettingsClient(this);
        Task<LocationSettingsResponse> task = client.checkLocationSettings(builder.build());

        task.addOnSuccessListener(this, locationSettingsResponse -> {
            // Location settings are satisfied. Proceed with location updates.
            requestNewLocation();
        });

        task.addOnFailureListener(this, e -> {
            if (e instanceof ResolvableApiException) {
                // Location settings are not satisfied, but this can be fixed by showing the user a dialog.
                try {
                    // Show the dialog by calling startResolutionForResult().
                    ResolvableApiException resolvable = (ResolvableApiException) e;
                    resolvable.startResolutionForResult(SafetyCheckInActivity.this, REQUEST_CHECK_SETTINGS);
                } catch (IntentSender.SendIntentException sendEx) {
                    // Ignore the error.
                }
            }
        });
    }

    private void requestNewLocation() {
        LocationRequest locationRequest = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 10000)
                .setMinUpdateIntervalMillis(5000)
                .build();

        LocationCallback locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult locationResult) {
                if (locationResult == null) {
                    return;
                }
                for (Location location : locationResult.getLocations()) {
                    if (location != null) {
                        checkUserLocationAgainstZones(location);
                        fusedLocationClient.removeLocationUpdates(this);
                        return;
                    }
                }
            }
        };

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, getMainLooper());
        }
    }

    private void checkUserLocationAgainstZones(Location userLocation) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            updateStatus("Error: User not logged in.", R.color.red);
            return;
        }

        db.collection("zones")
                .whereEqualTo("userId", user.getUid())
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    String resultMessage = "You are not in any marked zone.";
                    int color = R.color.black;

                    if (queryDocumentSnapshots.isEmpty()) {
                        updateStatus(resultMessage, color);
                        return;
                    }

                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        GeoPoint zoneLocation = document.getGeoPoint("location");
                        String zoneType = document.getString("type");
                        String zoneName = document.getString("name");

                        if (zoneLocation != null && zoneType != null && zoneName != null) {
                            float[] distance = new float[1];
                            Location.distanceBetween(
                                    userLocation.getLatitude(),
                                    userLocation.getLongitude(),
                                    zoneLocation.getLatitude(),
                                    zoneLocation.getLongitude(),
                                    distance
                            );

                            if (distance[0] <= PROXIMITY_THRESHOLD_METERS) {
                                if ("Danger".equals(zoneType)) {
                                    resultMessage = "You are in a DANGER zone: " + zoneName;
                                    color = R.color.red;
                                    break;
                                } else if ("Safe".equals(zoneType)) {
                                    resultMessage = "You are in a SAFE zone: " + zoneName;
                                    color = R.color.green;
                                }
                            }
                        }
                    }
                    updateStatus(resultMessage, color);
                })
                .addOnFailureListener(e -> {
                    updateStatus("Failed to retrieve zones. Please try again.", R.color.red);
                });
    }

    private void updateStatus(String message, int colorResId) {
        progressBar.setVisibility(View.GONE);
        statusTextView.setText(message);
        statusTextView.setTextColor(getResources().getColor(colorResId, null));
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                performSafetyCheck();
            } else {
                updateStatus("Location permission is required to perform a safety check.", R.color.red);
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CHECK_SETTINGS) {
            if (resultCode == RESULT_OK) {
                Toast.makeText(this, "Location is now enabled. Checking your location...", Toast.LENGTH_SHORT).show();
                requestNewLocation();
            } else {
                updateStatus("Location services are required to perform a safety check.", R.color.red);
            }
        }
    }
}