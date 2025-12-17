package com.example.tomatoplant.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.example.tomatoplant.data.entity.PointLog;

import java.util.List;

@Dao
public interface PointLogDao {

    // --- 改动点：增加了参数 type ---
    // 只有 plantType 匹配的记录才会被加起来
    @Query("SELECT SUM(points) FROM point_logs WHERE plantType = :type")
    LiveData<Integer> getTotalPoints(String type);

    @Insert
    void insert(PointLog log);

    @Query("SELECT * FROM point_logs WHERE timestamp >= :timestamp ORDER BY timestamp DESC")
    LiveData<List<PointLog>> getLogsSince(long timestamp);
}