package com.wit.example;

import androidx.appcompat.app.AppCompatActivity;

import android.annotation.SuppressLint;
import android.bluetooth.BluetoothDevice;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.AdapterView;
import android.widget.ListView;
import android.widget.Switch;
import android.widget.Toast;

import com.wit.example.UI.CustomAdapter;
import com.wit.example.UI.ListItem;
import com.wit.witsdk.Bluetooth.WitBluetoothManager;
import com.wit.witsdk.Device.DeviceManager;
import com.wit.witsdk.Device.DeviceModel;
import com.wit.witsdk.Device.Interface.DeviceDataListener;
import com.wit.witsdk.Device.Interface.DeviceFindListener;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Timer;
import java.util.TimerTask;
import java.io.FileWriter;
import java.io.IOException;
import java.io.File;

public class MainActivity extends AppCompatActivity implements DeviceDataListener, DeviceFindListener {

    private static final String TAG = "WitLOG";

    private final List<ListItem> findList = new ArrayList<>();
    private Timer timer;
    private CustomAdapter customAdapter;

    private final DeviceManager deviceManager = DeviceManager.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        WitBluetoothManager.requestPermissions(this);

        @SuppressLint("UseSwitchCompatOrMaterialCode")
        Switch swi = findViewById(R.id.switch1);
        swi.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                StartScan();
            } else {
                StopScan();
            }
        });

        ListView listView = findViewById(R.id.scanlist);
        customAdapter = new CustomAdapter(this, findList);
        listView.setAdapter(customAdapter);

        listView.setOnItemClickListener((parent, view, position, id) -> {
            ListItem clickedItem = (ListItem) parent.getItemAtPosition(position);
            ShowDevice(clickedItem.getTitle());
        });

        deviceManager.AddDeviceListener(this);
        deviceManager.AddDeviceFindListener(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if(timer!=null){
            timer.cancel();
            timer = null;
        }
        startUpdate();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if(timer!=null){
            timer.cancel();
            timer = null;
        }

        deviceManager.RemoveDeviceListener(this);
        deviceManager.RemoveDeviceFindListener(this);
    }

    private void startUpdate(){
        timer = new Timer();
        timer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                for (ListItem lis : findList){
                    DeviceModel deviceModel = DeviceManager.getInstance().GetDevice(lis.getTitle());
                    lis.setData(deviceModel.GetDataDisplayLine());
                }
                runOnUiThread(() -> customAdapter.notifyDataSetChanged());
            }
        }, 1000, 100);
    }

    private void StartScan(){
        findList.clear();
        CustomAdapter adapter = customAdapter;
        adapter.notifyDataSetChanged();
        DeviceManager.getInstance().CleanAllDevice();

        try {
            WitBluetoothManager.getInstance(this).startScan();
        } catch (Exception e) {
            Log.e(TAG, e.getMessage());
        }
    }

    private void StopScan(){
        try {
            WitBluetoothManager.getInstance(this).stopScan();
        } catch (Exception e) {
            Log.e(TAG, e.getMessage());
        }
    }

    private void ShowDevice(String deviceName){
        Intent intent = new Intent(this, DeviceActivity.class);
        intent.putExtra("DeviceName", deviceName);
        startActivity(intent);
    }

    @SuppressLint("MissingPermission")
    @Override
    public void onDeviceFound(BluetoothDevice device) {
        String deviceName = device.getName();
        if(deviceName != null && deviceName.startsWith("WT")){
            String name = deviceName + "(" + device.getAddress() +")";

            for(ListItem item : findList){
                if(Objects.equals(item.getTitle(), name)){
                    return;
                }
            }

            DeviceModel deviceModel = new DeviceModel(name, device);
            deviceManager.AddDevice(name, deviceModel);

            findList.add(new ListItem(name, "data"));
            runOnUiThread(() -> customAdapter.notifyDataSetChanged());

            try {
                deviceModel.Connect(MainActivity.this);
            } catch (Exception e) {
                Log.e(TAG, e.getMessage());
            }
        }
    }

    @Override
    public void OnReceive(String deviceName, String displayData) {

    }

    @Override
    public void OnStatusChange(String deviceName, boolean status) {
        if(status){
            Toast.makeText(this, deviceName + " Connected", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, deviceName + " Disconnect", Toast.LENGTH_SHORT).show();
        }
    }
}