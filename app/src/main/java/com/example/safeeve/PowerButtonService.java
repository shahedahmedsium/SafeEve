package com.example.safeeve;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

public class PowerButtonService extends Service {

    private static final String TAG = "PowerButtonService";
    private static final String CHANNEL_ID = "PowerButtonServiceChannel";
    private static final int NOTIFICATION_ID = 1;
    private static final long DOUBLE_PRESS_TIMEOUT_MILLIS = 500; // 500 milliseconds

    private long lastScreenOffTime = 0;

    private BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (Intent.ACTION_SCREEN_OFF.equals(action)) {
                long currentTime = System.currentTimeMillis();
                Log.d(TAG, "Screen off event detected. Current time: " + currentTime + ", Last time: " + lastScreenOffTime);

                if (currentTime - lastScreenOffTime < DOUBLE_PRESS_TIMEOUT_MILLIS) {
                    // Double press detected!
                    Log.d(TAG, "Double press detected! Starting voice recognition.");
                    startVoiceRecognition();
                    lastScreenOffTime = 0; // Reset the timer
                } else {
                    lastScreenOffTime = currentTime;
                }
            }
        }
    };

    private void startVoiceRecognition() {
        Intent voiceIntent = new Intent(this, VoiceCommandActivity.class);
        voiceIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(voiceIntent);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d(TAG, "Service created.");

        // Register the BroadcastReceiver for screen off events
        IntentFilter filter = new IntentFilter(Intent.ACTION_SCREEN_OFF);
        registerReceiver(receiver, filter);
    }

    @SuppressLint("ForegroundServiceType")
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Log.d(TAG, "Service started.");

        createNotificationChannel();
        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Power Button Listener")
                .setContentText("Listening for double press of power button.")
                .setSmallIcon(R.mipmap.ic_launcher)
                .setPriority(NotificationCompat.PRIORITY_MIN)
                .build();

        startForeground(NOTIFICATION_ID, notification);

        return START_STICKY;
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel serviceChannel = new NotificationChannel(
                    CHANNEL_ID,
                    "Power Button Service Channel",
                    NotificationManager.IMPORTANCE_LOW
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            manager.createNotificationChannel(serviceChannel);
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "Service destroyed.");
        unregisterReceiver(receiver);
        stopForeground(true);
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}