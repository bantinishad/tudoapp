package com.example.tudoapp1;





import android.app.AlarmManager;
import android.app.DatePickerDialog;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.*;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.*;

import java.util.*;

public class MainActivity extends AppCompatActivity {

    RecyclerView rvTasks;
    TaskAdapter adapter;
    List<TaskModel> taskList = new ArrayList<>();
    FirebaseFirestore db;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        db = FirebaseFirestore.getInstance();

        rvTasks = findViewById(R.id.rvTasks);
        rvTasks.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TaskAdapter(taskList);
        rvTasks.setAdapter(adapter);

        findViewById(R.id.fabAdd).setOnClickListener(v -> showAddDialog());


        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(
                    this,
                    android.Manifest.permission.POST_NOTIFICATIONS
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                        this,
                        new String[]{android.Manifest.permission.POST_NOTIFICATIONS},
                        101
                );
            }
        }

        // fetch tasks from Firestore
        listenTasksFromFirestore();
    }

    private void listenTasksFromFirestore() {
        db.collection("tasks")
                .orderBy("timestamp", Query.Direction.ASCENDING)
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        Toast.makeText(MainActivity.this, "Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                        return;
                    }
                    taskList.clear();
                    if (value != null) {
                        for (DocumentSnapshot doc : value.getDocuments()) {
                            TaskModel t = doc.toObject(TaskModel.class);
                            if (t != null) {
                                t.setId(doc.getId());
                                taskList.add(t);
                            }
                        }
                    }
                    adapter.updateList(taskList);
                });
    }

    private void showAddDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_task, null);
        EditText etTitle = view.findViewById(R.id.etTitle);
        EditText etDesc = view.findViewById(R.id.etDesc);
        TextView tvDate = view.findViewById(R.id.tvDate);

        final long[] chosenMillis = {0L};

        tvDate.setOnClickListener(v -> {
            final Calendar cal = Calendar.getInstance();
            DatePickerDialog dp = new DatePickerDialog(MainActivity.this, (view1, year, month, dayOfMonth) -> {
                TimePickerDialog tp = new TimePickerDialog(MainActivity.this, (timeView, hourOfDay, minute) -> {
                    cal.set(year, month, dayOfMonth, hourOfDay, minute, 0);
                    chosenMillis[0] = cal.getTimeInMillis();
                    tvDate.setText(android.text.format.DateFormat.format("dd MMM yyyy, HH:mm", cal));
                }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true);
                tp.show();
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
            dp.show();
        });

        new AlertDialog.Builder(this)
                .setTitle("Add Task")
                .setView(view)
                .setPositiveButton("Save", (dialog, which) -> {
                    String title = etTitle.getText().toString().trim();
                    String desc = etDesc.getText().toString().trim();
                    long ts = chosenMillis[0];

                    if (TextUtils.isEmpty(title) || ts == 0L) {
                        Toast.makeText(MainActivity.this, "Title and Date required", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    Map<String, Object> task = new HashMap<>();
                    task.put("title", title);
                    task.put("description", desc);
                    task.put("timestamp", ts);

                    db.collection("tasks")
                            .add(task)
                            .addOnSuccessListener(documentReference -> {
                                Toast.makeText(MainActivity.this, "Task saved", Toast.LENGTH_SHORT).show();
                                try {
                                    scheduleNotification(documentReference.getId(), title, desc, ts);
                                } catch (Exception e) {
                                    Log.e("MainActivity", "Failed to schedule notification", e);
                                    Toast.makeText(MainActivity.this, "Schedule failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                                }
                            })
                            .addOnFailureListener(e -> {
                                Toast.makeText(MainActivity.this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                            });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void scheduleNotification(String taskId, String title, String desc, long whenMillis) {
        try {
            if (taskId == null) {
                Log.w("MainActivity", "scheduleNotification called with null taskId");
                taskId = "task_" + System.currentTimeMillis();
            }

            Intent intent = new Intent(this, NotificationReceiver.class);
            intent.putExtra("taskId", taskId);
            intent.putExtra("title", title);
            intent.putExtra("description", desc);

            int requestCode = Math.abs(taskId.hashCode());
            PendingIntent pi = PendingIntent.getBroadcast(
                    this,
                    requestCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
            if (am == null) {
                Log.e("MainActivity", "AlarmManager is null");
                return;
            }

            long triggerAt = whenMillis < System.currentTimeMillis() ? System.currentTimeMillis() + 2000 : whenMillis;
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);

            Log.d("MainActivity", "Alarm set for " + triggerAt + " (taskId=" + taskId + ", req=" + requestCode + ")");
            Toast.makeText(this, "Notification scheduled", Toast.LENGTH_SHORT).show();

        } catch (SecurityException se) {
            Log.e("MainActivity", "SecurityException scheduling alarm", se);
            Toast.makeText(this, "Permission denied: " + se.getMessage(), Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Log.e("MainActivity", "Exception in scheduleNotification", e);
            Toast.makeText(this, "Error scheduling: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
