package com.example.tomatoplant.data.database;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.example.tomatoplant.data.dao.PointLogDao;
import com.example.tomatoplant.data.dao.TaskDao;
import com.example.tomatoplant.data.entity.PointLog;
import com.example.tomatoplant.data.entity.Task;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// Version = 2
@Database(entities = {PointLog.class, Task.class}, version = 2, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    public abstract PointLogDao pointLogDao();
    public abstract TaskDao taskDao();

    private static volatile AppDatabase INSTANCE;

    // --- 补回丢失的部分：定义后台线程池 ---
    private static final int NUMBER_OF_THREADS = 4;
    public static final ExecutorService databaseWriteExecutor =
            Executors.newFixedThreadPool(NUMBER_OF_THREADS);

    public static AppDatabase getDatabase(final Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                                    AppDatabase.class, "tomato_plant_db")
                            // 允许破坏性迁移 (升级数据库时重建)
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}