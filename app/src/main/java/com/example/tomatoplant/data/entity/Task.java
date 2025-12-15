package com.example.tomatoplant.data.entity;

// 引入 Room 的注解，如果这里爆红，说明步骤2的同步没成功
import androidx.room.Entity;
import androidx.room.PrimaryKey;

// 1. @Entity 注解告诉 Room 这是一个数据库表，表名叫 "tasks"
@Entity(tableName = "tasks")
public class Task {

    // 2. 主键，autoGenerate = true 表示 ID 会自动从1开始增加，不用我们手动管
    @PrimaryKey(autoGenerate = true)
    private int id;

    private String title;          // 任务标题

    // 0 = 单次, 1 = 每日, 2 = 工作日 (简单起见先用数字代替枚举，后面再优化)
    private int frequencyType;

    private boolean isCompleted;   // 是否完成

    private int rewardPoints;      // 这个任务奖励多少积分

    // --- 构造函数 (创建对象时用) ---
    public Task(String title, int frequencyType, int rewardPoints) {
        this.title = title;
        this.frequencyType = frequencyType;
        this.rewardPoints = rewardPoints;
        this.isCompleted = false; // 新建的任务默认是未完成的
    }

    // --- Getter 和 Setter 方法 ---
    // Room 数据库需要通过这些方法来读取和写入数据
    // 提示：你可以右键点击空白处 -> 选择 "生成 (Generate)" -> "Getter 和 Setter" -> 全选属性 -> 确定，快速生成。

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public int getFrequencyType() { return frequencyType; }
    public void setFrequencyType(int frequencyType) { this.frequencyType = frequencyType; }

    public boolean isCompleted() { return isCompleted; }
    public void setCompleted(boolean completed) { isCompleted = completed; }

    public int getRewardPoints() { return rewardPoints; }
    public void setRewardPoints(int rewardPoints) { this.rewardPoints = rewardPoints; }
}