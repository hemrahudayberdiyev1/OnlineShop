package com.hudayberdiyev.onlineshop.util;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

public class OrderNotificationHelper {
    private static final String CHANNEL_ORDERS_ID = "onlineshop_order_updates";
    private static final String CHANNEL_ORDERS_NAME = "Заказы и возвраты OnlineShop";

    private static final String CHANNEL_CHAT_ID = "onlineshop_chat_messages";
    private static final String CHANNEL_CHAT_NAME = "Чат поддержки OnlineShop";

    public static void showOrderNotification(Context context, int notificationId, String title, String message) {
        show(context, CHANNEL_ORDERS_ID, CHANNEL_ORDERS_NAME, android.R.drawable.ic_dialog_info, notificationId, title, message);
    }

    public static void showChatNotification(Context context, int notificationId, String title, String message) {
        show(context, CHANNEL_CHAT_ID, CHANNEL_CHAT_NAME, android.R.drawable.sym_action_chat, notificationId, title, message);
    }

    private static void show(Context context, String channelId, String channelName,
                             int iconRes, int notificationId, String title, String message) {
        if (context == null) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                return;
            }
        }

        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    channelId, channelName, NotificationManager.IMPORTANCE_HIGH);
            manager.createNotificationChannel(channel);
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, channelId)
                .setSmallIcon(iconRes)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true);

        manager.notify(notificationId, builder.build());
    }
}