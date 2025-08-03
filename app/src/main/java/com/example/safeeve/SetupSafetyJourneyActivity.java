package com.example.safeeve;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.GoogleApiAvailability;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

public class SetupSafetyJourneyActivity extends AppCompatActivity {

    private static final int LOCATION_PERMISSION_CODE = 1001;
    private static final int MAP_SELECTION_REQUEST = 1002;
    private static final int GPS_REQUEST_CODE = 1003;
    private static final int PLAY_SERVICES_RESOLUTION_REQUEST = 9000;

    private EditText etDestination;
    private Button btnSetDestination, btnSetTimer, btnStartJourney;
    private LatLng destinationLatLng;
    private String destinationAddress;
    private int journeyTimeMinutes = 15;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_setup_safety_journey);

        // Check Google Play Services availability first
        if (!checkGooglePlayServices()) {
            return;
        }

        initializeViews();
        setupButtonListeners();
    }

    private boolean checkGooglePlayServices() {
        GoogleApiAvailability apiAvailability = GoogleApiAvailability.getInstance();
        int resultCode = apiAvailability.isGooglePlayServicesAvailable(this);
        if (resultCode != ConnectionResult.SUCCESS) {
            if (apiAvailability.isUserResolvableError(resultCode)) {
                apiAvailability.getErrorDialog(this, resultCode, PLAY_SERVICES_RESOLUTION_REQUEST).show();
            } else {
                Toast.makeText(this, "This device is not supported", Toast.LENGTH_LONG).show();
                finish();
            }
            return false;
        }
        return true;
    }

    private void initializeViews() {
        etDestination = findViewById(R.id.et_destination);
        btnSetDestination = findViewById(R.id.btn_set_destination);
        btnSetTimer = findViewById(R.id.btn_set_timer);
        btnStartJourney = findViewById(R.id.btn_start_journey);
    }

    private void setupButtonListeners() {
        btnSetDestination.setOnClickListener(v -> checkPermissionsAndLaunchMap());
        btnSetTimer.setOnClickListener(v -> showTimePicker());
        btnStartJourney.setOnClickListener(v -> validateAndStartJourney());
    }

    private void checkPermissionsAndLaunchMap() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_PERMISSION_CODE);
        } else {
            checkGPSAndLaunchMap();
        }
    }

    private void checkGPSAndLaunchMap() {
        LocationManager locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        if (!locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            showEnableGPSDialog();
        } else {
            launchMapSelection();
        }
    }

    private void showEnableGPSDialog() {
        new AlertDialog.Builder(this)
                .setTitle("GPS Required")
                .setMessage("GPS is needed for accurate location services. Please enable GPS.")
                .setPositiveButton("Enable GPS", (dialog, which) -> {
                    Intent intent = new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS);
                    startActivityForResult(intent, GPS_REQUEST_CODE);
                })
                .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                .setCancelable(false)
                .show();
    }

    private void launchMapSelection() {
        try {
            Intent mapIntent = new Intent(this, MapSelectionActivity.class);
            startActivityForResult(mapIntent, MAP_SELECTION_REQUEST);
        } catch (Exception e) {
            Toast.makeText(this, "Error opening map: " + e.getMessage(), Toast.LENGTH_LONG).show();
            e.printStackTrace();
        }
    }

    private void showTimePicker() {
        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(0)
                .setMinute(15)
                .setTitleText("Set Journey Time Limit")
                .build();

        picker.addOnPositiveButtonClickListener(dialog -> {
            journeyTimeMinutes = picker.getHour() * 60 + picker.getMinute();
            journeyTimeMinutes = Math.max(1, journeyTimeMinutes);
            Toast.makeText(this, "Time set: " + journeyTimeMinutes + " minutes", Toast.LENGTH_SHORT).show();
        });

        picker.show(getSupportFragmentManager(), "timePicker");
    }

    private void validateAndStartJourney() {
        if (destinationLatLng == null) {
            Toast.makeText(this, "Please select a destination first", Toast.LENGTH_SHORT).show();
            return;
        }

        if (journeyTimeMinutes <= 0) {
            Toast.makeText(this, "Please set a valid time limit", Toast.LENGTH_SHORT).show();
            return;
        }

        startSafetyJourney();
    }

    private void startSafetyJourney() {
        Intent intent = new Intent(this, SafetyJourneyMonitorActivity.class);
        intent.putExtra("destination_lat", destinationLatLng.latitude);
        intent.putExtra("destination_lng", destinationLatLng.longitude);
        intent.putExtra("journey_time_minutes", journeyTimeMinutes);
        // You might want to pass the destination address as well
        intent.putExtra("destination_address", destinationAddress);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == MAP_SELECTION_REQUEST && resultCode == RESULT_OK && data != null) {
            destinationLatLng = new LatLng(
                    data.getDoubleExtra("latitude", 0),
                    data.getDoubleExtra("longitude", 0)
            );
            destinationAddress = data.getStringExtra("address");
            if (destinationAddress != null) {
                etDestination.setText(destinationAddress);
            } else {
                etDestination.setText("Selected Location");
            }

        } else if (requestCode == GPS_REQUEST_CODE) {
            // Check if GPS is enabled after the user returns from settings
            LocationManager locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                // GPS is enabled, now launch the map
                launchMapSelection();
            } else {
                Toast.makeText(this, "GPS is still disabled. Cannot select a location.", Toast.LENGTH_SHORT).show();
            }
        } else if (requestCode == PLAY_SERVICES_RESOLUTION_REQUEST) {
            // Check again after returning from Play Services dialog
            checkGooglePlayServices();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                checkGPSAndLaunchMap();
            } else {
                Toast.makeText(this, "Location permission is required to select a destination.", Toast.LENGTH_SHORT).show();
            }
        }
    }
}