package com.example.music;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.os.Bundle;
import android.os.Handler;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

public class MainActivity extends AppCompatActivity {

    Button button;
    Button buttonNext;       // Câu 2
    Button buttonDarkMode;   // Câu 3
    ImageView imageView;
    Context context;
    SeekBar seekBar;
    TextView textViewTime;   // Câu 1
    boolean isPlaying = false;
    Handler handler = new Handler(); // Dùng chung 1 handler tránh bị chạy nhiều lần

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        context = this;
        setContentView(R.layout.activity_main);

        // Ánh xạ view
        button = findViewById(R.id.button);
        imageView = findViewById(R.id.imageView);
        seekBar = findViewById(R.id.seekBar);
        textViewTime = findViewById(R.id.textViewTime);       // Câu 1
        buttonNext = findViewById(R.id.buttonNext);           // Câu 2
        buttonDarkMode = findViewById(R.id.buttonDarkMode);   // Câu 3

        // Tải ảnh bìa mặc định
        String imageUrl = "https://static-cse.canva.com/blob/1379502/1600w-1Nr6gsUndKw.jpg";
        MyThread myThread = new MyThread(imageUrl, context);
        myThread.start();

        // ===================== Câu 5: Khôi phục tiến trình =====================
        SharedPreferences prefs = getSharedPreferences("MusicPrefs", MODE_PRIVATE);
        int savedPosition = prefs.getInt("position", 0);
        if (savedPosition > 0 && MyService.mediaPlayer != null) {
            MyService.mediaPlayer.seekTo(savedPosition);
            seekBar.setProgress(savedPosition);
            int minutes = (savedPosition / 1000) / 60;
            int seconds = (savedPosition / 1000) % 60;
            textViewTime.setText(String.format("%02d:%02d", minutes, seconds));
        }

        // ===================== Nút Play/Pause =====================
        button.setOnClickListener(view -> {
            if (isPlaying) {
                if (MyService.mediaPlayer != null && MyService.mediaPlayer.isPlaying()) {
                    MyService.mediaPlayer.pause();
                    isPlaying = false;
                    button.setText("Play");
                }
            } else {
                startService(new Intent(this, MyService.class));
                isPlaying = true;
                button.setText("Pause");
                updateSeekBar();
            }
        });

        // ===================== Câu 2: Nút Next =====================
        buttonNext.setOnClickListener(view -> {

            String newImageUrl = "https://abbasite.com/uploads/2018/04/262.jpg";
            new MyThread(newImageUrl, context).start();


            if (MyService.mediaPlayer != null) {
                MyService.mediaPlayer.seekTo(0);
                MyService.mediaPlayer.start();
                isPlaying = true;
                button.setText("Pause");
                updateSeekBar();
            } else {
                startService(new Intent(this, MyService.class));
                isPlaying = true;
                button.setText("Pause");
                updateSeekBar();
            }
        });

        // ===================== Câu 3: Nút Dark Mode =====================
        // Cập nhật text nút theo chế độ hiện tại
        int nightMode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        if (nightMode == Configuration.UI_MODE_NIGHT_YES) {
            buttonDarkMode.setText("Light Mode");
        } else {
            buttonDarkMode.setText("Dark Mode");
        }

        buttonDarkMode.setOnClickListener(view -> {
            int currentMode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
            if (currentMode == Configuration.UI_MODE_NIGHT_YES) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
            }
        });

        // ===================== SeekBar kéo tay =====================
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser && MyService.mediaPlayer != null) {
                    MyService.mediaPlayer.seekTo(progress);
                }
            }
            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (MyService.mediaPlayer != null && MyService.mediaPlayer.isPlaying()) {
            isPlaying = true;
            button.setText("Pause");
        }
        updateSeekBar();
    }

    // ===================== Câu 1: Cập nhật SeekBar + thời gian mm:ss =====================
    private void updateSeekBar() {
        handler.removeCallbacksAndMessages(null);
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (MyService.mediaPlayer != null && MyService.mediaPlayer.isPlaying()) {
                    int duration = MyService.mediaPlayer.getDuration();
                    int position = MyService.mediaPlayer.getCurrentPosition();
                    seekBar.setMax(duration);
                    seekBar.setProgress(position);


                    int minutes = (position / 1000) / 60;
                    int seconds = (position / 1000) % 60;
                    textViewTime.setText(String.format("%02d:%02d", minutes, seconds));
                }
                handler.postDelayed(this, 1000);
            }
        }, 0);
    }

    @Override
    protected void onStop() {
        super.onStop();
        // Hiện notification khi thoát khỏi app
        if (isPlaying && ActivityCompat.checkSelfPermission(this,
                android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            Intent notificationIntent = new Intent(context, MainActivity.class);
            notificationIntent.setAction(Intent.ACTION_MAIN);
            notificationIntent.addCategory(Intent.CATEGORY_LAUNCHER);
            PendingIntent pendingIntent = PendingIntent.getActivity(context, 0,
                    notificationIntent, PendingIntent.FLAG_IMMUTABLE);
            NotificationManagerCompat notificationManager = NotificationManagerCompat.from(context);
            NotificationCompat.Builder builder = new NotificationCompat.Builder(this, "default")
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle("Music")
                    .setContentText("Nhạc đang phát")
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .setSound(null)
                    .setContentIntent(pendingIntent)
                    .setAutoCancel(true);
            notificationManager.notify(1, builder.build());
        }
    }

    // ===================== Câu 5: Lưu tiến trình khi kill app =====================
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (MyService.mediaPlayer != null) {
            int position = MyService.mediaPlayer.getCurrentPosition();
            SharedPreferences prefs = getSharedPreferences("MusicPrefs", MODE_PRIVATE);
            prefs.edit().putInt("position", position).apply();
        }
        handler.removeCallbacksAndMessages(null);
    }
}