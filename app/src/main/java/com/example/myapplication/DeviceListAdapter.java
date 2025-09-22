package com.example.myapplication;

import android.annotation.SuppressLint;
import android.bluetooth.BluetoothDevice;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;

import java.util.List;

public class DeviceListAdapter extends RecyclerView.Adapter<DeviceListAdapter.DeviceViewHolder> {
    //设备列表
    private final List<BluetoothDevice> devices;
    //设备点击监听器
    private final OnDeviceClickListener onDeviceClickListener;
    
    //设备点击监听器
    public interface OnDeviceClickListener {
        void onDeviceClick(BluetoothDevice device);
    }
    
    public DeviceListAdapter(List<BluetoothDevice> devices, OnDeviceClickListener listener) {
        this.devices = devices;
        this.onDeviceClickListener = listener;
    }
    
    //创建视图
    @NonNull
    @Override
    public DeviceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_device, parent, false);
        return new DeviceViewHolder(view);
    }
    
    //绑定视图
    @SuppressLint({"MissingPermission", "SetTextI18n"})
    @Override
    public void onBindViewHolder(@NonNull DeviceViewHolder holder, int position) {
        BluetoothDevice device = devices.get(position);
        
        // 获取设备名称
        String deviceName = getDeviceName(device);
        String roomInfo = getRoomInfo(device);
        
        holder.deviceNameText.setText(deviceName);
        holder.deviceAddressText.setText(roomInfo);
        
        // 设置点击事件
        holder.itemView.setOnClickListener(v -> {
            if (onDeviceClickListener != null) {
                onDeviceClickListener.onDeviceClick(device);
            }
        });
    }
    
    //获取设备名称
    @SuppressLint("MissingPermission")
    private String getDeviceName(BluetoothDevice device) {
        try {
            String name = device.getName();
            if (name != null && !name.trim().isEmpty()) {
                return name;
            }
        } catch (SecurityException e) {
            // 权限不足时的处理
        }
        return "未知设备";
    }
    
    //获取房间信息
    @SuppressLint("MissingPermission")
    private String getRoomInfo(BluetoothDevice device) {
        String address = device.getAddress();
        
        // 检查是否是已配对设备
        boolean isBonded = device.getBondState() == BluetoothDevice.BOND_BONDED;
        String bondStatus = isBonded ? "已配对" : "新设备";
        
        // 简化地址显示
        String shortAddress = address.substring(address.length() - 5); // 显示最后5位
        
        return bondStatus + " • " + shortAddress + " • 点击加入";
    }
    
    //获取设备数量
    @Override
    public int getItemCount() {
        return devices.size();
    }
    
    //设备视图
    public static class DeviceViewHolder extends RecyclerView.ViewHolder {
        TextView deviceNameText;
        TextView deviceAddressText;
        
        public DeviceViewHolder(@NonNull View itemView) {
            // 调用父类构造函数
            super(itemView);
            // 获取设备名称文本
            deviceNameText = itemView.findViewById(R.id.deviceNameText);
            // 获取设备地址文本
            deviceAddressText = itemView.findViewById(R.id.deviceAddressText);
        }
    }
} 