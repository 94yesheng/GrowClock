package com.example.tomatoplant.data.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "point_logs")
public class PointLog {

    @PrimaryKey(autoGenerate = true)
    private int id;

    private int points;      // 变动的积分 (例如 +50 或 -10)
    private long timestamp;  // 发生的时间 (毫秒)
    private String reason;   // 原因 (例如 "完成任务", "专注时长")

    public PointLog(int points, long timestamp, String reason) {
        this.points = points;
        this.timestamp = timestamp;
        this.reason = reason;
    }

    // --- Getter / Setter ---
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getPoints() { return points; }
    public void setPoints(int points) { this.points = points; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}