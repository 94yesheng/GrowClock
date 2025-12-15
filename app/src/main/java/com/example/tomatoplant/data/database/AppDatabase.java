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

// 1. 注解：声明包含哪些表 (entities)，版本号是 1
@Database(entities = {Task.class, PointLog.class}, version = 2, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    // 2. 暴露 Dao 给外面用
    public abstract TaskDao taskDao();

    // 3. 加上这一行，暴露新的 Dao
    public abstract PointLogDao pointLogDao();

    // 3. 单例模式 (Singleton)：确保整个 APP 只有一个数据库实例，避免资源浪费
    private static volatile AppDatabase INSTANCE;

    // 4. 固定线程池：用于在后台执行数据库读写 (不能在主线程读写数据库，否则APP会卡死)
    public static final ExecutorService databaseWriteExecutor =
            Executors.newFixedThreadPool(4);

    public static AppDatabase getDatabase(final Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    // 创建数据库
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                                    AppDatabase.class, "tomato_plant_database")
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}