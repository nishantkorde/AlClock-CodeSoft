package com.example.alclock;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private AlarmAdapter adapter;
    private List<Alarm> alarmList;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }

        prefs = getSharedPreferences("AlarmPrefs", MODE_PRIVATE);
        alarmList = loadAlarms();

        recyclerView = findViewById(R.id.recyclerViewAlarms);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AlarmAdapter(alarmList);
        recyclerView.setAdapter(adapter);

        FloatingActionButton fab = findViewById(R.id.fabAddAlarm);
        fab.setOnClickListener(v -> showTimePicker());
    }

    private void showTimePicker() {
        Calendar c = Calendar.getInstance();
        int hour = c.get(Calendar.HOUR_OF_DAY);
        int minute = c.get(Calendar.MINUTE);

        TimePickerDialog timePickerDialog = new TimePickerDialog(this,
                (view, hourOfDay, minuteOfHour) -> {
                    Alarm newAlarm = new Alarm(System.currentTimeMillis(), hourOfDay, minuteOfHour, "Alarm", true);
                    alarmList.add(newAlarm);
                    saveAlarms(alarmList);
                    adapter.notifyDataSetChanged();
                    scheduleAlarm(newAlarm);
                    Toast.makeText(this, "Alarm set!", Toast.LENGTH_SHORT).show();
                }, hour, minute, false);
        timePickerDialog.show();
    }

    private void scheduleAlarm(Alarm alarm) {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(this, AlarmReceiver.class);

        // FIX: We MUST pass the ALARM_ID so the Receiver knows which alarm is ringing!
        intent.putExtra("ALARM_ID", (int) alarm.id);

        // FLAG_IMMUTABLE is required for Android 12+
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this, (int) alarm.id, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, alarm.hour);
        calendar.set(Calendar.MINUTE, alarm.minute);
        calendar.set(Calendar.SECOND, 0);

        // If time has passed today, schedule for tomorrow
        if (calendar.before(Calendar.getInstance())) {
            calendar.add(Calendar.DATE, 1);
        }

        // Set exact alarm
        alarmManager.setExact(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
    }

    private void cancelAlarm(Alarm alarm) {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(this, AlarmReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this, (int) alarm.id, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        alarmManager.cancel(pendingIntent);
    }

    private void saveAlarms(List<Alarm> alarms) {
        try {
            JSONArray jsonArray = new JSONArray();
            for (Alarm a : alarms) {
                JSONObject obj = new JSONObject();
                obj.put("id", a.id);
                obj.put("hour", a.hour);
                obj.put("minute", a.minute);
                obj.put("label", a.label);
                obj.put("isActive", a.isActive);
                jsonArray.put(obj);
            }
            prefs.edit().putString("alarms_data", jsonArray.toString()).apply();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private List<Alarm> loadAlarms() {
        List<Alarm> list = new ArrayList<>();
        try {
            String data = prefs.getString("alarms_data", "[]");
            JSONArray jsonArray = new JSONArray(data);
            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject obj = jsonArray.getJSONObject(i);
                list.add(new Alarm(
                        obj.getLong("id"),
                        obj.getInt("hour"),
                        obj.getInt("minute"),
                        obj.getString("label"),
                        obj.getBoolean("isActive")
                ));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    class Alarm {
        long id;
        int hour, minute;
        String label;
        boolean isActive;

        public Alarm(long id, int hour, int minute, String label, boolean isActive) {
            this.id = id;
            this.hour = hour;
            this.minute = minute;
            this.label = label;
            this.isActive = isActive;
        }
    }

    class AlarmAdapter extends RecyclerView.Adapter<AlarmAdapter.ViewHolder> {
        private List<Alarm> alarms;

        public AlarmAdapter(List<Alarm> alarms) {
            this.alarms = alarms;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.alaram_list, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Alarm alarm = alarms.get(position);

            String amPm = alarm.hour >= 12 ? "PM" : "AM";
            int displayHour = alarm.hour > 12 ? alarm.hour - 12 : (alarm.hour == 0 ? 12 : alarm.hour);
            String timeText = String.format(Locale.getDefault(), "%02d:%02d %s", displayHour, alarm.minute, amPm);

            holder.tvTime.setText(timeText);
            holder.tvLabel.setText(alarm.label);

            holder.switchAlarm.setOnCheckedChangeListener(null);
            holder.switchAlarm.setChecked(alarm.isActive);

            holder.switchAlarm.setOnCheckedChangeListener((buttonView, isChecked) -> {
                alarm.isActive = isChecked;
                saveAlarms(alarms);
                if (isChecked) {
                    scheduleAlarm(alarm);
                } else {
                    cancelAlarm(alarm);
                }
            });
        }

        @Override
        public int getItemCount() { return alarms.size(); }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvTime, tvLabel;
            Switch switchAlarm;
            public ViewHolder(View itemView) {
                super(itemView);
                tvTime = itemView.findViewById(R.id.tvAlarmTime);
                tvLabel = itemView.findViewById(R.id.tvAlarmLabel);
                switchAlarm = itemView.findViewById(R.id.switchAlarm);
            }
        }
    }
}