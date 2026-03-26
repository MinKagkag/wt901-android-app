package com.wit.example;

import androidx.appcompat.app.AppCompatActivity;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.wit.witsdk.Device.DeviceManager;
import com.wit.witsdk.Device.DeviceModel;
import com.wit.witsdk.Device.Interface.DeviceDataListener;

import java.io.File;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.Timer;
import java.util.TimerTask;

import java.text.SimpleDateFormat;
import java.util.Date;

public class DeviceActivity extends AppCompatActivity implements DeviceDataListener {

    private static final String TAG = "WitLOG";

    private DeviceModel deviceModel;
    private DeviceManager deviceManager = DeviceManager.getInstance();
    private TextView dataView;
    private Timer timer;

    private boolean isRecording = false;
    private File currentFile;
    private String selectedDeviceName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_device);

        Intent intent = getIntent();
        selectedDeviceName = intent.getStringExtra("DeviceName");
        deviceModel = deviceManager.GetDevice(selectedDeviceName);

        TextView textView = findViewById(R.id.textView);
        textView.setText(selectedDeviceName);

        dataView = findViewById(R.id.textView2);

        //  ปุ่ม Record
        Button btnRecord = findViewById(R.id.btnRecord);
        btnRecord.setOnClickListener(v -> {
            isRecording = !isRecording;

            if (isRecording) {

                String fileName = selectedDeviceName.replaceAll("[^A-Za-z0-9]", "_");

                currentFile = new File(getExternalFilesDir(null),
                        fileName + "_" + System.currentTimeMillis() + ".csv");

                try {
                    FileWriter writer = new FileWriter(currentFile, true);
                    writer.append("timestamp,ax,ay,az,gx,gy,gz,hx,hy,hz\n");
                    writer.close();
                } catch (Exception e) {
                    e.printStackTrace();
                }

                btnRecord.setText("Stop Recording");
                Toast.makeText(this, "Start Recording", Toast.LENGTH_SHORT).show();

            } else {
                btnRecord.setText("Start Recording");
                Toast.makeText(this, "Stop Recording", Toast.LENGTH_SHORT).show();
            }
        });

        deviceManager.AddDeviceListener(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
        startUpdate();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
        deviceManager.RemoveDeviceListener(this);
    }

    private void startUpdate() {
        if (deviceModel == null) return;

        timer = new Timer();
        timer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                runOnUiThread(() ->
                        dataView.setText(deviceModel.GetDataDisplay())
                );
            }
        }, 1000, 100);
    }

    // รับข้อมูล
    @Override
    public void OnReceive(String deviceName, String displayData) {

        // ✅ กันหลายตัว (สำคัญมาก)
        if (!selectedDeviceName.contains(deviceName)) return;

        Log.d("RAW", displayData);

        if (isRecording && currentFile != null) {
            saveToCSV(displayData);
        }
    }

    // parse + save (เวอร์ชัน FIX แล้ว)
    private void saveToCSV(String displayData) {
        try {
            FileWriter writer = new FileWriter(currentFile, true);

            String timestamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss")
                    .format(new Date());

            float ax=0, ay=0, az=0;
            float gx=0, gy=0, gz=0;
            float hx=0, hy=0, hz=0;

            String[] lines = displayData.split("\n");

            for (String line : lines) {


                if (line.contains("AccX")) {
                    String[] parts = line.split("\\t");
                    for (String p : parts) {
                        if (p.contains("AccX")) ax = Float.parseFloat(p.split(":")[1].trim());
                        if (p.contains("AccY")) ay = Float.parseFloat(p.split(":")[1].trim());
                        if (p.contains("AccZ")) az = Float.parseFloat(p.split(":")[1].trim());
                    }
                }

                if (line.contains("AsX")) {
                    String[] parts = line.split("\\t");
                    for (String p : parts) {
                        if (p.contains("AsX")) gx = Float.parseFloat(p.split(":")[1].trim());
                        if (p.contains("AsY")) gy = Float.parseFloat(p.split(":")[1].trim());
                        if (p.contains("AsZ")) gz = Float.parseFloat(p.split(":")[1].trim());
                    }
                }

                // 🔥 Magnet (HX)
                if (line.contains("HX")) {
                    String[] parts = line.split("\\t");
                    for (String p : parts) {
                        if (p.contains("HX")) hx = Float.parseFloat(p.split(":")[1].trim());
                        if (p.contains("HY")) hy = Float.parseFloat(p.split(":")[1].trim());
                        if (p.contains("HZ")) hz = Float.parseFloat(p.split(":")[1].trim());
                    }
                }
            }

            Log.d("PARSED",
                    "ax=" + ax +
                            ", ay=" + ay +
                            ", az=" + az +
                            ", gx=" + gx +
                            ", gy=" + gy +
                            ", gz=" + gz +
                            ", hx=" + hx +
                            ", hy=" + hy +
                            ", hz=" + hz
            );

            writer.append(timestamp + "," +
                    ax + "," + ay + "," + az + "," +
                    gx + "," + gy + "," + gz + "," +
                    hx + "," + hy + "," + hz + "\n");

            writer.flush();
            writer.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void OnStatusChange(String deviceName, boolean status) {
        Log.i(TAG, deviceName + (status ? " Connected" : " Disconnect"));
    }
}