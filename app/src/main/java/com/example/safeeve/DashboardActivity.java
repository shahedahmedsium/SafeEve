package com.example.safeeve;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.telephony.SmsManager;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.app.ActivityCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class DashboardActivity extends AppCompatActivity {

    Button btnSOS, btnShareLocation, btnFakeCall, btnSafetyCheckIn, btnVoiceActivation, btnSafeDangerZone;
    private FirebaseAuth mAuth;
    private FusedLocationProviderClient fusedLocationClient;

    private static final int LOCATION_PERMISSION_CODE = 1001;
    private static final int SMS_PERMISSION_CODE = 1002;
    private static final String PREFS_NAME = "sos_contacts";
    private static final String KEY_CONTACTS_LIST = "contacts_list";

    private LocationRequest locationRequest;
    private LocationCallback locationCallback;
    private boolean isSosTriggered = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        mAuth = FirebaseAuth.getInstance();

        MaterialToolbar toolbar = findViewById(R.id.topAppBar);
        setSupportActionBar(toolbar);

        btnSOS = findViewById(R.id.btn_sos);
        btnShareLocation = findViewById(R.id.btn_location);
        btnFakeCall = findViewById(R.id.btn_fake_call);
        btnSafetyCheckIn = findViewById(R.id.btn_checkin);
        btnVoiceActivation = findViewById(R.id.btn_voice_activation);
        btnSafeDangerZone = findViewById(R.id.btn_safe_zone);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult locationResult) {
                if (locationResult == null) {
                    return;
                }
                for (Location location : locationResult.getLocations()) {
                    if (location != null) {
                        if (isSosTriggered) {
                            sendSOSMessage(location);
                        } else {
                            shareCurrentLocation(location);
                        }
                        fusedLocationClient.removeLocationUpdates(locationCallback);
                        isSosTriggered = false;
                        break;
                    }
                }
            }
        };

        btnSOS.setOnClickListener(view -> showSosOptionsDialog());

        btnShareLocation.setOnClickListener(v -> {
            isSosTriggered = false;
            if (isLocationEnabled()) {
                if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                    ActivityCompat.requestPermissions(this,
                            new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                            LOCATION_PERMISSION_CODE);
                } else {
                    startLocationUpdates();
                }
            } else {
                showEnableLocationDialog();
            }
        });

        btnFakeCall.setOnClickListener(view -> {
            Toast.makeText(this, "Fake call will arrive in 5 seconds...", Toast.LENGTH_SHORT).show();
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                Intent intent = new Intent(this, FakeCallActivity.class);
                startActivity(intent);
            }, 5000); // 5000 milliseconds = 5 seconds
        });

        btnSafetyCheckIn.setOnClickListener(view -> {
            // First check location permission
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                        LOCATION_PERMISSION_CODE);
                return;
            }

            // Then launch setup activity
            Intent intent = new Intent(this, SetupSafetyJourneyActivity.class);
            startActivity(intent);
        });
        btnVoiceActivation.setOnClickListener(view -> startActivity(new Intent(this, VoiceActivationActivity.class)));
        btnSafeDangerZone.setOnClickListener(view -> startActivity(new Intent(this, SafeDengerZoneActivity.class)));
    }

    private void showSosOptionsDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Emergency SOS");

        String[] options = {"Send SOS", "Add/Edit Contact"};
        builder.setItems(options, (dialog, which) -> {
            if (which == 0) { // Send SOS was clicked
                SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                String json = prefs.getString(KEY_CONTACTS_LIST, null);

                if (json == null || json.equals("[]")) {
                    Toast.makeText(this, "Please add emergency contacts first.", Toast.LENGTH_LONG).show();
                } else {
                    isSosTriggered = true;
                    checkSmsPermissionAndSend();
                }
            } else if (which == 1) { // Add/Edit Contact was clicked
                startActivity(new Intent(this, SOSActivity.class));
            }
        });
        builder.show();
    }

    private void checkSmsPermissionAndSend() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.SEND_SMS}, SMS_PERMISSION_CODE);
        } else {
            if (isLocationEnabled()) {
                if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                    ActivityCompat.requestPermissions(this,
                            new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                            LOCATION_PERMISSION_CODE);
                } else {
                    startLocationUpdates();
                }
            } else {
                showEnableLocationDialog();
            }
        }
    }

    private void sendSOSMessage(Location location) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        Gson gson = new Gson();
        String json = prefs.getString(KEY_CONTACTS_LIST, null);
        Type type = new TypeToken<ArrayList<EmergencyContact>>() {}.getType();
        List<EmergencyContact> contactList = gson.fromJson(json, type);

        if (contactList != null && !contactList.isEmpty()) {
            double lat = location.getLatitude();
            double lng = location.getLongitude();
            String locationUrl = "https://maps.google.com/?q=" + lat + "," + lng;
            String message = "Emergency! I need help. My current location is: " + locationUrl;

            SmsManager smsManager = SmsManager.getDefault();
            for (EmergencyContact contact : contactList) {
                try {
                    smsManager.sendTextMessage(contact.getNumber(), null, message, null, null);
                    Toast.makeText(this, "Emergency SMS sent to " + contact.getName(), Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    Toast.makeText(this, "Failed to send SMS to " + contact.getName(), Toast.LENGTH_LONG).show();
                    e.printStackTrace();
                }
            }
        } else {
            Toast.makeText(this, "No emergency contacts found.", Toast.LENGTH_LONG).show();
        }
    }

    private boolean isLocationEnabled() {
        LocationManager locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        return locationManager != null && (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
                || locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER));
    }

    private void showEnableLocationDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Enable Location")
                .setMessage("Location services are required to share your current location. Please enable GPS or network location.")
                .setPositiveButton("Open Settings", (dialog, which) -> {
                    Intent intent = new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS);
                    startActivity(intent);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void startLocationUpdates() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_PERMISSION_CODE);
            return;
        }

        Toast.makeText(this, "Fetching location...", Toast.LENGTH_SHORT).show();

        locationRequest = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000)
                .setMinUpdateIntervalMillis(500)
                .build();

        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper());
    }

    private void shareCurrentLocation(Location location) {
        double lat = location.getLatitude();
        double lng = location.getLongitude();

        String locationUrl = "https://maps.google.com/?q=" + lat + "," + lng;
        String shareText = "Here's my current location:\n" + locationUrl;

        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_TEXT, shareText);

        startActivity(Intent.createChooser(shareIntent, "Share your location via"));
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                if (isSosTriggered) {
                    checkSmsPermissionAndSend();
                } else {
                    startLocationUpdates();
                }
            } else {
                Toast.makeText(this, "Location permission denied. Cannot proceed.", Toast.LENGTH_SHORT).show();
            }
        } else if (requestCode == SMS_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startLocationUpdates();
            } else {
                Toast.makeText(this, "SMS permission denied. Cannot send SOS message.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.theme_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_profile) {
            startActivity(new Intent(this, ProfileActivity.class));
            return true;
        } else if (id == R.id.action_report_issue) {
            startActivity(new Intent(this, ReportIssueActivity.class));
            return true;
        } else if (id == R.id.action_send_feedback) {
            startActivity(new Intent(this, SendFeedBackActivity.class));
            return true;
        } else if (id == R.id.light_theme) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
            return true;
        } else if (id == R.id.dark_theme) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
            return true;
        } else if (id == R.id.system_theme) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
            return true;
        } else if (id == R.id.action_logout) {
            mAuth.signOut();
            Intent intent = new Intent(DashboardActivity.this, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}