package com.example.tomatoplant.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.example.tomatoplant.data.entity.PointLog;

import java.util.List;

@Dao
public interface PointLogDao {

    // 1. 记一笔账
    @Insert
    void insert(PointLog log);

    // 2. 算出总积分 (求和)
    // LiveData 会在积分变化时自动通知界面刷新
    @Query("SELECT SUM(points) FROM point_logs")
    LiveData<Integer> getTotalPoints();

    // --- 新增：查询指定时间之后的所有记录 ---
    // 我们会算出7天前的时间戳传进来，数据库把那之后的所有记录还给我们
    @Query("SELECT * FROM point_logs WHERE timestamp >= :startTime ORDER BY timestamp ASC")
    LiveData<List<PointLog>> getLogsSince(long startTime);
}