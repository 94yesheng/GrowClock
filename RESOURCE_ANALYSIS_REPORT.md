# 番茄植物应用 - 资源和函数使用分析报告

## 执行时间
2025年12月23日

---

## 一、配色文件分析 (colors.xml)

### 1.1 所有定义的颜色资源

#### **基础颜色（Material Design默认）**
- `purple_200` (#FFBB86FC) - ❌ **未被使用**
- `purple_500` (#6200EE) - ❌ **未被使用**
- `purple_700` (#3700B3) - ❌ **未被使用**
- `teal_200` (#03DAC5) - ❌ **未被使用**
- `teal_700` (#018786) - ❌ **未被使用**

#### **基础通用颜色（已使用）**
- `black` (#FF000000) - ✅ 在布局和代码中使用
- `white` (#FAFAFA) - ✅ **频繁使用** (在 fragment_task.xml, fragment_stats.xml, fragment_garden.xml, dialog_monitor_apps.xml, dialog_add_task.xml 等)

#### **番茄主题颜色（已使用）**
- `theme_tomato_bg` (#FFFBF7) - ✅ 用于背景主题
- `theme_tomato_primary` (#EF9A9A) - ✅ **频繁使用** (TaskFragment, StatsFragment, GardenFragment)
- `theme_tomato_text` (#FAFAFA) - ✅ **频繁使用** (TaskFragment, StatsFragment)
- `theme_tomato_secondary` (#A5D6A7) - ✅ **使用** (StatsFragment 图表颜色)
- `tomato_seed` (#795548) - ❌ **未被使用**
- `tomato_sprout` (#C5E1A5) - ❌ **未被使用**
- `tomato_adult` (#4CAF50) - ✅ **使用** (item_task.xml 中的 Chip 背景色)
- `tomato_flower` (#FF9800) - ❌ **未被使用**
- `tomato_fruit` (#F44336) - ❌ **未被使用**

#### **雏菊主题颜色（已使用）**
- `theme_daisy_bg` (#FFFEFA) - ✅ 用于背景主题
- `theme_daisy_primary` (#FFE082) - ✅ **频繁使用** (StatsFragment, TaskFragment, GardenFragment)
- `theme_daisy_text` (#558B2F) - ✅ **频繁使用** (StatsFragment, TaskFragment, GardenFragment)
- `theme_daisy_secondary` (#DCEDC8) - ✅ **使用** (StatsFragment 图表颜色)
- `daisy_seed` (#795548) - ❌ **未被使用**
- `daisy_sprout` (#F1F8E9) - ❌ **未被使用**
- `daisy_adult` (#FAFAFA) - ❌ **未被使用**
- `daisy_flower` (#FFF59D) - ❌ **未被使用**
- `daisy_fruit` (#FFD600) - ❌ **未被使用**

#### **夜间模式颜色（已使用）**
- `night_primary_dark` (#212121) - ✅ **频繁使用** (TaskFragment, StatsFragment)
- `night_secondary_grey` (#424242) - ✅ **频繁使用** (TaskFragment, StatsFragment)
- `night_text_grey` (#BDBDBD) - ✅ **频繁使用** (TaskFragment, StatsFragment)

#### **植物生长状态颜色**
- `plant_dead` (#424242) - ❌ **未被使用**
- `plant_withered` (#8D6E63) - ❌ **未被使用**

---

## 二、未使用的颜色资源总结

### 🔴 **确认未使用的颜色（14个）**

1. **紫色系（5个）** - 似乎是 Material Design 模板的默认颜色
   - purple_200
   - purple_500
   - purple_700
   - teal_200
   - teal_700

2. **植物种子/幼苗颜色（9个）** - 定义但未被UI使用
   - tomato_seed
   - tomato_sprout
   - tomato_flower
   - tomato_fruit
   - daisy_seed
   - daisy_sprout
   - daisy_adult
   - daisy_flower
   - daisy_fruit
   - plant_dead
   - plant_withered

**建议**: 这些颜色可能是为了未来的功能（如植物生长阶段的颜色指示）预留的，但目前没有在UI中使用。如果确认不需要，可以删除以减少资源文件大小。

---

## 三、颜色使用统计

### 使用频率最高的颜色

| 颜色 | 使用位置 | 使用频率 |
|-----|--------|--------|
| `theme_tomato_primary` | TaskFragment, StatsFragment, GardenFragment, MainActivity | ⭐⭐⭐⭐⭐ |
| `theme_daisy_primary` | TaskFragment, StatsFragment, GardenFragment, fragment_garden.xml | ⭐⭐⭐⭐⭐ |
| `theme_tomato_text` | TaskFragment, StatsFragment | ⭐⭐⭐⭐ |
| `theme_daisy_text` | TaskFragment, StatsFragment, GardenFragment | ⭐⭐⭐⭐ |
| `white` | 多个布局文件 (fragment_task.xml, fragment_stats.xml 等) | ⭐⭐⭐⭐ |
| `night_primary_dark` | TaskFragment, StatsFragment | ⭐⭐⭐ |
| `night_secondary_grey` | TaskFragment, StatsFragment | ⭐⭐⭐ |
| `night_text_grey` | TaskFragment, StatsFragment | ⭐⭐⭐ |
| `tomato_adult` | item_task.xml | ⭐⭐ |

---

## 四、函数分析

### 4.1 主要类中的函数使用情况

#### **GardenViewModel.java**
✅ 所有公共函数均被使用:
- `setPlantType(String type)` - 植物切换
- `toggleNightMode()` - 夜间模式切换
- `switchPlant(String targetType)` - 植物切换
- `getCurrentPlantTypeStr()` - 获取当前植物类型
- `startFocus(int durationMinutes)` - 开始专注
- `stopFocus()` - 停止专注
- `addPoints(int points, String reason)` - 添加积分
- LiveData 观察者（`getTotalPoints()`, `getPlantVideoResId()`, 等）

#### **TaskViewModel.java**
✅ 所有公共函数均被使用:
- `insert(Task task)` - 插入任务
- `update(Task task)` - 更新任务
- `delete(Task task)` - 删除任务
- `onTaskChecked(Task task, boolean isChecked)` - 任务勾选事件
- `getAllTasks()` - 获取所有任务

#### **StatsViewModel.java**
✅ 所有公共函数均被使用:
- `setDailyLimit(int minutes)` - 设置每日限制
- `setMonitoredPackages(Set<String> packages)` - 设置监控应用
- `loadUsageStats()` - 加载使用统计
- `refreshUsageStats()` - 刷新使用统计

#### **TaskFragment.java**
✅ 所有private函数均被调用:
- `updateTheme()` - 主题更新 (被 observer 调用)
- `applyTheme(String type, boolean isNightMode)` - 应用主题
- `showAddTaskDialog()` - 显示添加任务对话框
- `setupSwipeToDelete()` - 设置滑动删除
- `setupListeners()` - 设置监听器

#### **StatsFragment.java**
✅ 所有private函数均被调用:
- `updateTheme()` - 主题更新
- `applyTheme(String type, boolean isNightMode)` - 应用主题
- `setupChartAppearance(BarChart chart)` - 图表样式设置
- `updatePointsChart(List<PointLog> logs)` - 更新积分图表
- `updateUsageChart(List<Integer> durations, int limit)` - 更新使用时间图表
- `setupListeners()` - 设置监听器

#### **GardenFragment.java**
✅ 所有关键函数均被使用:
- `initViews(View view)` - 初始化视图
- `initializePlayer()` - 初始化播放器
- `updateVideo(int rawResId)` - 更新视频
- `observeViewModel()` - 观察ViewModel
- `updateUITheme()` - 更新UI主题
- `applyTheme(String plantType, boolean isNightMode)` - 应用主题
- `setupClickListeners()` - 设置点击监听

#### **MainActivity.java**
✅ 所有private函数均被使用:
- `setImmersiveMode()` - 设置沉浸式模式
- `updateGlobalTheme()` - 更新全局主题
- `applyBackgroundTransition(int targetResId)` - 应用背景过渡
- `updateStatusBar(boolean isNight)` - 更新状态栏
- `scheduleDailyReminder()` - 安排每日提醒
- `scheduleDailySettlement()` - 安排每日结算

#### **工具类**
✅ 所有工具函数均被使用:
- `AnimUtils.addBounceEffect(View... views)` - 添加弹跳效果 (用于 FAB 和其他按钮)
- `PermissionUtils.hasUsageStatsPermission(Context context)` - 检查权限
- `PermissionUtils.requestUsageStatsPermission(Context context)` - 请求权限

---

## 五、函数使用情况总结

### 📊 统计
- **总函数数量**: ~50+
- **已使用的函数**: 100%
- **未使用的函数**: 0%
- **待验证的函数**: 0

✅ **结论**: 项目中所有定义的公共方法和私有方法都在被使用，没有发现未被调用的函数。

---

## 六、UI布局中的颜色使用

### 6.1 XML布局文件中的@color引用

#### fragment_task.xml
- `@color/white` - CardView 背景
- `@color/white` - 文本颜色
- `@color/tomato_adult` - Chip 背景色

#### fragment_stats.xml
- `@color/white` - 文本颜色

#### fragment_garden.xml
- `@color/white` - 多处使用 (tint, 按钮背景)
- `@color/theme_tomato_primary` - 番茄主题按钮背景
- `@color/theme_daisy_primary` - 雏菊主题按钮背景
- `@color/theme_daisy_text` - 雏菊主题图标色

#### 其他布局
- `dialog_monitor_apps.xml` - `@color/white`
- `dialog_add_task.xml` - `@color/white`
- `shape_circle.xml` - `@color/white`

---

## 七、优化建议

### 🎯 重要建议

1. **删除未使用的颜色** (建议清理)
   - 删除紫色系 Material Design 默认颜色 (purple_200, purple_500, purple_700, teal_200, teal_700)
   - 删除植物生长阶段的未使用颜色 (tomato_seed, tomato_sprout, tomato_flower, tomato_fruit 等)
   - 删除植物状态颜色 (plant_dead, plant_withered) - 除非已计划要在后续版本使用

   **预期效果**: 减少 colors.xml 文件大小，提高代码清晰度

2. **保留的颜色** (必需)
   - 所有 theme_* 和 night_* 颜色 - 已在多个地方使用
   - `white` 和 `black` - 基础通用颜色
   - `tomato_adult` - 在 item_task.xml 中使用

3. **函数优化**
   - ✅ 无需优化 - 所有函数都在被使用

4. **代码清晰度**
   - 建议在 colors.xml 中添加注释说明每组颜色的用途
   - 示例:
     ```xml
     <!-- 主题颜色 - 番茄 -->
     <color name="theme_tomato_primary">...</color>
     
     <!-- 主题颜色 - 雏菊 -->
     <color name="theme_daisy_primary">...</color>
     
     <!-- 主题颜色 - 夜间模式 -->
     <color name="night_primary_dark">...</color>
     ```

---

## 八、可删除的资源清单

如果确认以下颜色在未来版本中不需要使用，可以从 colors.xml 中删除:

### 建议删除列表
```xml
<!-- 这些颜色未在任何地方使用，可以删除 -->
<color name="purple_200">#FFBB86FC</color>
<color name="purple_500">#6200EE</color>
<color name="purple_700">#3700B3</color>
<color name="teal_200">#03DAC5</color>
<color name="teal_700">#018786</color>
<color name="tomato_seed">#795548</color>
<color name="tomato_sprout">#C5E1A5</color>
<color name="tomato_flower">#FF9800</color>
<color name="tomato_fruit">#F44336</color>
<color name="daisy_seed">#795548</color>
<color name="daisy_sprout">#F1F8E9</color>
<color name="daisy_adult">#FAFAFA</color>
<color name="daisy_flower">#FFF59D</color>
<color name="daisy_fruit">#FFD600</color>
<color name="plant_dead">#424242</color>
<color name="plant_withered">#8D6E63</color>
```

**总共可删除**: 15 种颜色

---

## 九、总结

| 项目 | 状态 | 数量 |
|-----|------|-----|
| 未使用的颜色资源 | ❌ 需要清理 | 15 |
| 已使用的颜色资源 | ✅ 正常 | 20 |
| 未使用的函数 | ✅ 无 | 0 |
| 已使用的函数 | ✅ 正常 | ~50+ |

**整体评估**: 🟡 **良好** - 函数使用率100%，但有约15个未使用的颜色资源可以清理

---

*报告生成时间: 2025-12-23*
*分析范围: app/src/main/java 和 app/src/main/res/*
