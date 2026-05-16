package com.example.note;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.app.AlertDialog;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Menu;
import android.widget.Button;
import android.widget.CalendarView;
import android.widget.EditText;
import android.widget.Toast;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.Calendar;

public class MainActivity extends AppCompatActivity {

    CalendarView calendarView;
    EditText noteEditText;
    Button saveButton;
    Button todayButton;
    Button darkModeButton;
    String fileName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Câu 3: Đọc chế độ đã lưu, mặc định theo hệ thống nếu chưa có
        SharedPreferences modePref = getSharedPreferences("settings", MODE_PRIVATE);
        int savedMode = modePref.getInt("nightMode", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        AppCompatDelegate.setDefaultNightMode(savedMode);

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        calendarView   = findViewById(R.id.calendarView);
        noteEditText   = findViewById(R.id.noteEditText);
        saveButton     = findViewById(R.id.saveButton);
        todayButton    = findViewById(R.id.todayButton);
        darkModeButton = findViewById(R.id.darkModeButton);

        // Câu 1: Disable nút Lưu khi chưa có nội dung
        saveButton.setEnabled(false);
        saveButton.setAlpha(0.5f);

        // Câu 1: Theo dõi nội dung EditText để bật/tắt nút Lưu
        noteEditText.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void afterTextChanged(Editable s) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.toString().trim().isEmpty()) {
                    saveButton.setEnabled(false);
                    saveButton.setAlpha(0.5f);
                } else {
                    saveButton.setEnabled(true);
                    saveButton.setAlpha(1.0f);
                }
            }
        });

        // Câu 2: Nút Hôm nay – chuyển lịch về ngày hiện tại
        todayButton.setOnClickListener(v -> {
            calendarView.setDate(System.currentTimeMillis(), true, true);
        });

        // Câu 3: Nút bật/tắt chế độ tối thủ công
        darkModeButton.setOnClickListener(v -> {
            int mode = AppCompatDelegate.getDefaultNightMode();
            int newMode;
            if (mode == AppCompatDelegate.MODE_NIGHT_YES) {
                newMode = AppCompatDelegate.MODE_NIGHT_NO;
                darkModeButton.setText("Chế độ tối");
            } else {
                newMode = AppCompatDelegate.MODE_NIGHT_YES;
                darkModeButton.setText("Chế độ sáng");
            }
            // Lưu lại lựa chọn để giữ nguyên khi Activity restart
            getSharedPreferences("settings", MODE_PRIVATE)
                    .edit().putInt("nightMode", newMode).apply();
            AppCompatDelegate.setDefaultNightMode(newMode);
        });

        SharedPreferences pref = getPreferences(MODE_PRIVATE);
        int savedYear = pref.getInt("year", 0);
        if (savedYear != 0) {
            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.YEAR, savedYear);
            cal.set(Calendar.MONTH, pref.getInt("month", 0));
            cal.set(Calendar.DAY_OF_MONTH, pref.getInt("dayOfMonth", 0));
            calendarView.setDate(cal.getTimeInMillis());
        }

        // Xử lý sự kiện khi ngày trên CalendarView được chọn
        calendarView.setOnDateChangeListener((calendarView, year, month, dayOfMonth) -> {
            fileName = String.format("%02d_%02d_%04d", dayOfMonth, month + 1, year);
            noteEditText.setText("");
            SharedPreferences.Editor editor = getPreferences(MODE_PRIVATE).edit();
            editor.putInt("year", year).apply();
            editor.putInt("month", month).apply();
            editor.putInt("dayOfMonth", dayOfMonth).apply();
            try {
                FileInputStream fis = openFileInput(fileName);
                InputStreamReader isr = new InputStreamReader(fis);
                BufferedReader bufferedReader = new BufferedReader(isr);
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = bufferedReader.readLine()) != null) {
                    sb.append(line).append("\n");
                }
                fis.close();
                noteEditText.setText(sb);
            } catch (IOException e) {
                e.printStackTrace();
            }
        });

        // Câu 5: Gọi API POST khi nhấn nút Lưu
        saveButton.setOnClickListener(view -> {
            String noteContent = noteEditText.getText().toString();

            String url = "https://dummyjson.com/todos/add";
            RequestQueue queue = Volley.newRequestQueue(this);

            JSONObject body = new JSONObject();
            try {
                body.put("todo", noteContent);
                body.put("completed", false);
                body.put("userId", 1);
            } catch (JSONException e) {
                e.printStackTrace();
            }

            JsonObjectRequest request = new JsonObjectRequest(
                    Request.Method.POST, url, body,
                    response -> {
                        new AlertDialog.Builder(this)
                                .setMessage("Đã lưu ghi chú thành công")
                                .setPositiveButton("OK", null)
                                .show();
                    },
                    error -> {
                        Toast.makeText(this, "Lỗi khi lưu ghi chú", Toast.LENGTH_LONG).show();
                    }
            );

            queue.add(request);
        });
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add("12");
        return super.onCreateOptionsMenu(menu);
    }
}