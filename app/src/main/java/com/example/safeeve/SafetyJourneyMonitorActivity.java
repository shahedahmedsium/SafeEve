package com.example.safeeve;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.telephony.SmsManager;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.maps.model.LatLng;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class SafetyJourneyMonitorActivity extends AppCompatActivity {

    private static final int LOCATION_PERMISSION_CODE = 1001;
    private static final int SMS_PERMISSION_CODE = 1002;
    private static final double DESTINATION_RADIUS_METERS = 100.0;

    private FusedLocationProviderClient fusedLocationClient;
    private LocationRequest locationRequest;
    private LocationCallback locationCallback;

    private TextView tvStatus, tvTimeRemaining;
    private CountDownTimer countDownTimer;

    private LatLng destination;
    private long journeyTimeMillis;
    private boolean destinationReached = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_safety_journey_monitor);

        tvStatus = findViewById(R.id.tv_journey_status);
        tvTimeRemaining = findViewById(R.id.tv_time_remaining);

        // Get journey parameters from intent
        double destLat = getIntent().getDoubleExtra("destination_lat", 0);
        double destLng = getIntent().getDoubleExtra("destination_lng", 0);
        int journeyTimeMinutes = getIntent().getIntExtra("journey_time_minutes", 15);

        destination = new LatLng(destLat, destLng);
        journeyTimeMillis = journeyTimeMinutes * 60 * 1000;

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // Setup location updates
        locationRequest = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 10000)
                .setMinUpdateIntervalMillis(5000)
                .build();

        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult locationResult) {
                if (locationResult == null || destinationReached) {
                    return;
                }

                for (Location location : locationResult.getLocations()) {
                    if (location != null) {
                        checkDestinationProximity(location);
                    }
                }
            }
        };

        // Start the countdown timer
        startCountdownTimer();

        // Start location updates
        startLocationUpdates();
    }

    private void startCountdownTimer() {
        countDownTimer = new CountDownTimer(journeyTimeMillis, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                int minutes = (int) (millisUntilFinished / 1000) / 60;
                int seconds = (int) (millisUntilFinished / 1000) % 60;
                tvTimeRemaining.setText(String.format("%02d:%02d", minutes, seconds));
            }

            @Override
            public void onFinish() {
                if (!destinationReached) {
                    triggerEmergencySOS();
                }
            }
        }.start();
    }

    private void checkDestinationProximity(Location location) {
        float[] results = new float[1];
        Location.distanceBetween(
                location.getLatitude(),
                location.getLongitude(),
                destination.latitude,
                destination.longitude,  // Fixed: removed parentheses
                results
        );

        float distance = results[0];

        if (distance <= DESTINATION_RADIUS_METERS) {
            destinationReached = true;
            countDownTimer.cancel();
            tvStatus.setText("You have safely reached your destination!");
            Toast.makeText(this, "Safety check-in complete!", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void triggerEmergencySOS() {
        stopLocationUpdates();

        tvStatus.setText("You didn't reach your destination in time! Sending SOS...");

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.SEND_SMS},
                    SMS_PERMISSION_CODE);
            return;
        }

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.getLastLocation()
                    .addOnSuccessListener(this, location -> {
                        if (location != null) {
                            sendSOSMessage(location);
                        } else {
                            startLocationUpdatesForSOS();
                        }
                    });
        } else {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_PERMISSION_CODE);
        }
    }

    private void sendSOSMessage(Location location) {
        SharedPreferences prefs = getSharedPreferences("sos_contacts", Context.MODE_PRIVATE);
        Gson gson = new Gson();
        String json = prefs.getString("contacts_list", null);
        Type type = new TypeToken<ArrayList<EmergencyContact>>() {}.getType();
        List<EmergencyContact> contactList = gson.fromJson(json, type);

        if (contactList != null && !contactList.isEmpty()) {
            double lat = location.getLatitude();
            double lng = location.getLongitude();
            String locationUrl = "https://maps.google.com/?q=" + lat + "," + lng;
            String message = "EMERGENCY! I didn't reach my destination in time. My current location is: " + locationUrl;

            SmsManager smsManager = SmsManager.getDefault();
            for (EmergencyContact contact : contactList) {
                try {
                    smsManager.sendTextMessage(contact.getNumber(), null, message, null, null);
                    Toast.makeText(this, "SOS sent to " + contact.getName(), Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    Toast.makeText(this, "Failed to send to " + contact.getName(), Toast.LENGTH_SHORT).show();
                    e.printStackTrace();
                }
            }
        } else {
            Toast.makeText(this, "No emergency contacts found", Toast.LENGTH_LONG).show();
        }

        finish();
    }

    private void startLocationUpdates() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, null);
        } else {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_PERMISSION_CODE);
        }
    }

    private void startLocationUpdatesForSOS() {
        LocationRequest sosLocationRequest = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000)
                .setMinUpdateIntervalMillis(500)
                .build();

        LocationCallback sosCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult locationResult) {
                if (locationResult == null) {
                    return;
                }

                for (Location location : locationResult.getLocations()) {
                    if (location != null) {
                        sendSOSMessage(location);
                        fusedLocationClient.removeLocationUpdates(this);
                        break;
                    }
                }
            }
        };

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.requestLocationUpdates(sosLocationRequest, sosCallback, null);
        }
    }

    private void stopLocationUpdates() {
        if (locationCallback != null) {
            fusedLocationClient.removeLocationUpdates(locationCallback);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopLocationUpdates();
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startLocationUpdates();
            } else {
                Toast.makeText(this, "Location permission required", Toast.LENGTH_SHORT).show();
                finish();
            }
        } else if (requestCode == SMS_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                triggerEmergencySOS();
            } else {
                Toast.makeText(this, "SMS permission required", Toast.LENGTH_SHORT).show();
                finish();
            }
        }
    }
}