package com.example.tomatoplant.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.example.tomatoplant.data.entity.Task;

import java.util.List;

@Dao
public interface TaskDao {

    // 1. 插入一条新任务
    @Insert
    void insert(Task task);

    // 2. 删除任务
    @Delete
    void delete(Task task);

    // 3. 更新任务 (比如把状态改为“已完成”)
    @Update
    void update(Task task);

    // 4. 查询所有任务
    // LiveData 是个神奇的东西：一旦数据库里的数据变了，
    // 界面上显示的列表会自动刷新，不需要你手动去刷新！
    @Query("SELECT * FROM tasks ORDER BY id DESC")
    LiveData<List<Task>> getAllTasks();

    // --- 新增以下两个方法 ---

    // 1. 同步获取所有已完成的任务 (供后台 Worker 使用，不需要 LiveData)
    @Query("SELECT * FROM tasks WHERE isCompleted = 1")
    List<Task> getCompletedTasksSync();

    // 2. 批量更新任务 (用于一次性重置多个任务的状态)
    @Update
    void updateTasks(List<Task> tasks);
}