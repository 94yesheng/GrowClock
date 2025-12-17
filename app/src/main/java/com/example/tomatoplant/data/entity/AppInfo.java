package com.example.tomatoplant.data.entity;

import android.graphics.drawable.Drawable;

public class AppInfo {
    private String appName;
    private String packageName; // ★★★ 必须有包名，用于唯一标识应用
    private Drawable icon;
    private boolean isSelected;

    public AppInfo(String appName, String packageName, Drawable icon) {
        this.appName = appName;
        this.packageName = packageName;
        this.icon = icon;
        this.isSelected = false; // 默认不选中
    }

    public String getAppName() {
        return appName;
    }

    public String getPackageName() {
        return packageName;
    }

    public Drawable getIcon() {
        return icon;
    }

    public boolean isSelected() {
        return isSelected;
    }

    public void setSelected(boolean selected) {
        isSelected = selected;
    }
}