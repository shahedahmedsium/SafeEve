package com.example.safeeve;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.IntentSender;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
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
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.GeoPoint;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.HashMap;
import java.util.Map;

public class SafeDengerZoneActivity extends AppCompatActivity implements OnMapReadyCallback {

    private static final int LOCATION_PERMISSION_REQUEST_CODE = 100;
    private static final int REQUEST_CHECK_SETTINGS = 101;
    private GoogleMap mMap;
    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_safe_denger_zone);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {
        mMap = googleMap;

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_PERMISSION_REQUEST_CODE);
            return;
        }

        mMap.setMyLocationEnabled(true);
        checkLocationSettingsAndRequestLocation();

        Toast.makeText(this, "Long-press on the map to mark a zone.", Toast.LENGTH_LONG).show();

        mMap.setOnMapLongClickListener(latLng -> showMarkZoneDialog(latLng, null, null));

        mMap.setOnInfoWindowClickListener(marker -> showEditDeleteDialog(marker));

        loadExistingZones();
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
            requestNewLocation();
        });

        task.addOnFailureListener(this, e -> {
            if (e instanceof ResolvableApiException) {
                try {
                    ResolvableApiException resolvable = (ResolvableApiException) e;
                    resolvable.startResolutionForResult(SafeDengerZoneActivity.this, REQUEST_CHECK_SETTINGS);
                } catch (IntentSender.SendIntentException sendEx) {
                    // Ignore the error.
                }
            }
        });
    }

    @SuppressLint("MissingPermission")
    private void requestNewLocation() {
        LocationRequest locationRequest = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 10000)
                .setMinUpdateIntervalMillis(5000)
                .build();

        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult locationResult) {
                super.onLocationResult(locationResult);
                if (locationResult == null) {
                    return;
                }
                for (Location location : locationResult.getLocations()) {
                    if (location != null) {
                        LatLng currentLocation = new LatLng(location.getLatitude(), location.getLongitude());
                        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(currentLocation, 15));
                        fusedLocationClient.removeLocationUpdates(locationCallback);
                        return;
                    }
                }
            }
        };

        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, getMainLooper());
    }

    private void showMarkZoneDialog(LatLng latLng, String currentType, String documentId) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Mark this location");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 20, 50, 20);

        final EditText inputName = new EditText(this);
        inputName.setHint("Name this location (e.g., Home, Park)");
        layout.addView(inputName);

        final String[] zoneTypes = {"Safe", "Danger"};
        final int[] checkedItem = {-1};
        builder.setSingleChoiceItems(zoneTypes, checkedItem[0], (dialog, which) -> checkedItem[0] = which);

        if (currentType != null) {
            inputName.setText(mMap.addMarker(new MarkerOptions().position(latLng)).getTitle());
            for (int i = 0; i < zoneTypes.length; i++) {
                if (zoneTypes[i].equals(currentType)) {
                    checkedItem[0] = i;
                    break;
                }
            }
        }

        builder.setView(layout);

        builder.setPositiveButton("Save", (dialog, which) -> {
            String locationName = inputName.getText().toString().trim();
            String zoneType = (checkedItem[0] != -1) ? zoneTypes[checkedItem[0]] : null;

            if (!locationName.isEmpty() && zoneType != null) {
                if (documentId == null) {
                    saveZoneToFirestore(latLng, locationName, zoneType);
                } else {
                    updateZoneInFirestore(documentId, latLng, locationName, zoneType);
                }
            } else {
                Toast.makeText(SafeDengerZoneActivity.this, "Please enter a name and select a zone type.", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void showEditDeleteDialog(Marker marker) {
        String documentId = (String) marker.getTag();
        if (documentId == null) {
            return;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Manage Zone");
        builder.setMessage("What would you like to do with this zone?");

        builder.setPositiveButton("Change Type", (dialog, which) -> {
            showMarkZoneDialog(marker.getPosition(), marker.getSnippet().replace("Type: ", ""), documentId);
        });

        builder.setNegativeButton("Delete Zone", (dialog, which) -> {
            deleteZoneFromFirestore(documentId, marker);
        });

        builder.setNeutralButton("Cancel", null);
        builder.show();
    }


    private void saveZoneToFirestore(LatLng latLng, String locationName, String zoneType) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "Please log in to save a zone.", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> zone = new HashMap<>();
        zone.put("userId", user.getUid());
        zone.put("name", locationName);
        zone.put("type", zoneType);
        zone.put("location", new GeoPoint(latLng.latitude, latLng.longitude));

        db.collection("zones").add(zone)
                .addOnSuccessListener(documentReference -> {
                    Marker marker = mMap.addMarker(new MarkerOptions().position(latLng).title(locationName).snippet("Type: " + zoneType));
                    marker.setTag(documentReference.getId()); // Store document ID in marker tag
                    Toast.makeText(SafeDengerZoneActivity.this, "Zone saved successfully!", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(SafeDengerZoneActivity.this, "Failed to save zone: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void updateZoneInFirestore(String documentId, LatLng latLng, String locationName, String zoneType) {
        Map<String, Object> updatedData = new HashMap<>();
        updatedData.put("name", locationName);
        updatedData.put("type", zoneType);

        db.collection("zones").document(documentId).update(updatedData)
                .addOnSuccessListener(aVoid -> {
                    // Find and update the marker on the map
                    mMap.clear();
                    loadExistingZones();
                    Toast.makeText(SafeDengerZoneActivity.this, "Zone updated successfully!", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(SafeDengerZoneActivity.this, "Failed to update zone: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void deleteZoneFromFirestore(String documentId, Marker marker) {
        db.collection("zones").document(documentId).delete()
                .addOnSuccessListener(aVoid -> {
                    marker.remove();
                    Toast.makeText(SafeDengerZoneActivity.this, "Zone deleted successfully!", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(SafeDengerZoneActivity.this, "Failed to delete zone: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }


    private void loadExistingZones() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            db.collection("zones")
                    .whereEqualTo("userId", user.getUid())
                    .get()
                    .addOnSuccessListener(queryDocumentSnapshots -> {
                        for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                            String name = document.getString("name");
                            String type = document.getString("type");
                            GeoPoint geoPoint = document.getGeoPoint("location");
                            if (geoPoint != null) {
                                LatLng latLng = new LatLng(geoPoint.getLatitude(), geoPoint.getLongitude());
                                Marker marker = mMap.addMarker(new MarkerOptions().position(latLng).title(name).snippet("Type: " + type));
                                marker.setTag(document.getId()); // Store document ID in marker tag
                            }
                        }
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(this, "Failed to load existing zones.", Toast.LENGTH_SHORT).show();
                    });
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                onMapReady(mMap);
            } else {
                Toast.makeText(this, "Location permission is required to use this feature.", Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CHECK_SETTINGS) {
            if (resultCode == RESULT_OK) {
                Toast.makeText(this, "Location is now enabled. Getting your location...", Toast.LENGTH_SHORT).show();
                requestNewLocation();
            } else {
                Toast.makeText(this, "Location services are required to show your position on the map.", Toast.LENGTH_LONG).show();
            }
        }
    }
}