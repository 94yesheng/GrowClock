package com.example.tomatoplant.viewmodel;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.example.tomatoplant.data.dao.PointLogDao;
import com.example.tomatoplant.data.database.AppDatabase;
import com.example.tomatoplant.data.dao.TaskDao;
import com.example.tomatoplant.data.entity.PointLog;
import com.example.tomatoplant.data.entity.Task;

import java.util.List;

// 注意这里继承 AndroidViewModel，因为它需要 Application Context 来获取数据库
public class TaskViewModel extends AndroidViewModel {

    private final TaskDao taskDao;
    private final PointLogDao pointLogDao; // 新增
    private final LiveData<List<Task>> allTasks;
    private GardenViewModel gardenViewModel; // 新增：引用GardenViewModel

    public TaskViewModel(@NonNull Application application) {
        super(application);
        // 获取数据库实例
        AppDatabase db = AppDatabase.getDatabase(application);
        taskDao = db.taskDao();
        pointLogDao = db.pointLogDao(); // 获取 Dao
        allTasks = taskDao.getAllTasks();
    }

    // 新增：设置GardenViewModel引用
    public void setGardenViewModel(GardenViewModel gardenViewModel) {
        this.gardenViewModel = gardenViewModel;
    }

    // 1. 获取所有任务 (给 UI 观察用)
    public LiveData<List<Task>> getAllTasks() {
        return allTasks;
    }

    // 2. 插入新任务 (必须在后台线程执行)
    public void insert(Task task) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            taskDao.insert(task);
        });
    }

    // 3. 更新任务状态 (必须在后台线程执行)
    public void update(Task task) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            taskDao.update(task);
        });
    }

    // 4. 删除任务
    public void delete(Task task) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            taskDao.delete(task);
        });
    }

    public void onTaskChecked(Task task, boolean isChecked) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            // 1. 更新任务状态
            task.setCompleted(isChecked);
            taskDao.update(task);

            // 2. 如果是“完成”操作，则加分
            if (isChecked) {
                // 获取当前植物类型，如果为null则默认为 "tomato"
                String currentType = (gardenViewModel != null && gardenViewModel.getCurrentPlantTypeStr() != null) 
                        ? gardenViewModel.getCurrentPlantTypeStr() 
                        : "tomato";
                pointLogDao.insert(new PointLog(200, System.currentTimeMillis(), "完成任务: " + task.getTitle(), currentType));
            } else {
                // 如果取消勾选，要不要扣分？简单起见，暂时不扣，或者你可以 insert 一个负分
                String currentType = (gardenViewModel != null && gardenViewModel.getCurrentPlantTypeStr() != null) 
                        ? gardenViewModel.getCurrentPlantTypeStr() 
                        : "tomato";
                pointLogDao.insert(new PointLog(-200, System.currentTimeMillis(), "取消任务: " + task.getTitle(), currentType));
            }
        });
    }
}