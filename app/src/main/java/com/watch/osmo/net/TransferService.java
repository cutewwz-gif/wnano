package com.watch.osmo.net;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

import com.wai.wnano.MainActivity;
import com.watch.osmo.util.Diag;

/**
 * Foreground service for an in-progress camera transfer.
 *
 * ColorOS Watch review rules forbid holding a wake lock. This service only keeps
 * the process eligible to run and shows a clearable progress notification.
 */
public class TransferService extends Service {

    private static final String CHANNEL_ID = "wnano_transfer";
    private static final int NOTIFICATION_ID = 0x05A0;

    private NotificationManager notificationManager;

    public static void start(Context context) {
        Intent intent = new Intent(context, TransferService.class);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent);
            } else {
                context.startService(intent);
            }
        } catch (RuntimeException e) {
            Diag.w("TransferService start failed: " + e);
        }
    }

    public static void stop(Context context) {
        try {
            context.stopService(new Intent(context, TransferService.class));
        } catch (RuntimeException e) {
            Diag.w("TransferService stop failed: " + e);
        }
    }

    public static void update(Context context, String text, int percent, boolean done) {
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.notify(NOTIFICATION_ID, buildNotification(context, text, percent, done));
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && notificationManager != null) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "传输",
                    NotificationManager.IMPORTANCE_LOW);
            channel.setShowBadge(false);
            notificationManager.createNotificationChannel(channel);
        }
        startForeground(NOTIFICATION_ID, buildNotification(this, "准备传输…", 0, false));
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_NOT_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private static Notification buildNotification(Context context, String text, int percent, boolean done) {
        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder = new Notification.Builder(context, CHANNEL_ID);
        } else {
            builder = new Notification.Builder(context);
        }
        builder.setContentTitle("Wnano");
        builder.setContentText(text);
        builder.setSmallIcon(android.R.drawable.stat_sys_download);
        builder.setOngoing(!done);
        builder.setOnlyAlertOnce(true);
        builder.setAutoCancel(done);
        if (!done && percent > 0) {
            builder.setProgress(100, Math.min(100, percent), false);
        } else if (!done) {
            builder.setProgress(100, 0, true);
        }
        Intent open = new Intent(context, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pi = PendingIntent.getActivity(context, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        builder.setContentIntent(pi);
        return builder.build();
    }
}
