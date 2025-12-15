package com.example.tomatoplant.data.entity;

import android.graphics.drawable.Drawable;

public class AppInfo {
    private String appName;
    private String packageName; // 应用的身份证号 (如 com.tencent.mm)
    private Drawable icon;      // 应用图标
    private boolean isSelected; // 用户是否勾选

    public AppInfo(String appName, String packageName, Drawable icon) {
        this.appName = appName;
        this.packageName = packageName;
        this.icon = icon;
        this.isSelected = false;
    }

    // Getter & Setter
    public String getAppName() { return appName; }
    public String getPackageName() { return packageName; }
    public Drawable getIcon() { return icon; }
    public boolean isSelected() { return isSelected; }
    public void setSelected(boolean selected) { isSelected = selected; }
}