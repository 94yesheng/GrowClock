package com.example.tomatoplant.data.entity;

import androidx.room.Entity;
import androidx.room.Ignore; // 务必导入这个包
import androidx.room.PrimaryKey;

@Entity(tableName = "point_logs")
public class PointLog {
    @PrimaryKey(autoGenerate = true)
    public int id;

    public int points;
    public long timestamp;
    public String reason;

    // --- 新增字段：植物类型 ---
    // 例如存 "tomato" 或 "daisy"
    public String plantType;

    // 构造函数 1：包含所有字段 (Room 使用这个)
    public PointLog(int points, long timestamp, String reason, String plantType) {
        this.points = points;
        this.timestamp = timestamp;
        this.reason = reason;
        this.plantType = plantType;
    }

    // 构造函数 2：旧代码兼容模式 (必须加 @Ignore)
    // 如果不传类型，默认归为 "tomato" (番茄)
    @Ignore
    public PointLog(int points, long timestamp, String reason) {
        this(points, timestamp, reason, "tomato");
    }

    // Getters and Setters
    public int getPoints() { return points; }
    public long getTimestamp() { return timestamp; }
    public String getReason() { return reason; }
    public String getPlantType() { return plantType; }
    public void setPlantType(String plantType) { this.plantType = plantType; }
}