package com.example.tudoapp1;


import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.*;
import android.util.Log;
import com.google.firebase.firestore.*;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {

            FirebaseFirestore db = FirebaseFirestore.getInstance();
            db.collection("tasks")
                    .whereGreaterThan("timestamp", System.currentTimeMillis())
                    .get()
                    .addOnSuccessListener(queryDocumentSnapshots -> {
                        for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                            String id = doc.getId();
                            String title = doc.getString("title");
                            String desc = doc.getString("description");
                            Long ts = doc.getLong("timestamp");
                            if (ts != null) {
                                // schedule alarm same as MainActivity
                                Intent i = new Intent(context, NotificationReceiver.class);
                                i.putExtra("taskId", id);
                                i.putExtra("title", title);
                                i.putExtra("description", desc);
                                PendingIntent pi = PendingIntent.getBroadcast(context, Math.abs(id.hashCode()), i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                                AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
                                if (am != null) {
                                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ts, pi);
                                }
                            }
                        }
                    })
                    .addOnFailureListener(e -> Log.e("BootReceiver", "Failed to reschedule: " + e.getMessage()));
        }
    }
}
