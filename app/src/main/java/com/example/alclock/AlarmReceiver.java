package com.example.alclock;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.widget.Toast;
import androidx.core.app.NotificationCompat;

public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        int alarmId = intent.getIntExtra("ALARM_ID", -1);

        Toast.makeText(context, "⏰ ALARM IS RINGING!", Toast.LENGTH_LONG).show();

        // 1. Create an Intent to launch your alarmRing Activity
        Intent ringIntent = new Intent(context, alarmRing.class);
        ringIntent.putExtra("ALARM_ID", alarmId);
        ringIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        // 2. Direct Launch Fallback (Works if app is in foreground or Android < 10)
        try {
            context.startActivity(ringIntent);
        } catch (Exception e) {
            e.printStackTrace();
        }

        // 3. Wrap it in a Full-Screen PendingIntent to bypass Android 10+ background restrictions
        PendingIntent fullScreenPendingIntent = PendingIntent.getActivity(
                context,
                alarmId,
                ringIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        // 4. Setup the Notification Manager
        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        String channelId = "ALARM_CHANNEL_ID";

        // Fetch default alarm sound as a failsafe
        Uri alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    channelId,
                    "Alarm Ringing",
                    NotificationManager.IMPORTANCE_HIGH
            );
            // Attach sound to channel as well
            channel.setSound(alarmSound, null);
            notificationManager.createNotificationChannel(channel);
        }

        // 5. Build and fire the notification with setFullScreenIntent
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, channelId)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("Alarm Ringing!")
                .setContentText("Tap to Snooze or Dismiss")
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setSound(alarmSound) // Backup sound just in case screen fails to wake
                .setFullScreenIntent(fullScreenPendingIntent, true) // Forces screen to wake up!
                .setAutoCancel(true)
                .setOngoing(true);

        notificationManager.notify(alarmId, builder.build());
    }
}