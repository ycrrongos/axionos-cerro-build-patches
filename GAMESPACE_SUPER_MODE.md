# GameSpace「超级破坏神模式」补丁

来源：`axionos_porting_bundle` / AlphaDroid 移植思路，已适配 AxionOS **Compose 版 GameHub** 设置入口（`GameHubScreen` → `GlobalSettingsPanel`）。

## 功能

| 开关 | SharedPreferences | 行为 |
|------|-------------------|------|
| 强制 120Hz | `gamespace_force_120hz` | 游戏会话内写 `PEAK_REFRESH_RATE` / `MIN_REFRESH_RATE` = 120 |
| 高性能锁频 | `gamespace_super_performance_mode` | 会话内锁 CPU/GPU 最高频，结束恢复；需 system uid + sepolicy |
| 放宽温控 | `gamespace_relaxed_thermal_policy` | 与高性能共用电池广播；≥53°C Toast 并退出会话回桌面 |

## 涉及文件

- `packages/apps/GameSpace/...`（见 `patches/0003-gamespace-super-destroyer-mode.patch` 或 `packages/apps/GameSpace/` 完整副本）
- `device/nubia/sm8650-common/sepolicy/vendor/system_app.te`（`system_app` 写 cpufreq / kgsl）

## 应用步骤

### 1. GameSpace

在 AxionOS 源码根目录：

```bash
PATCH=/path/to/axionos-cerro-build-patches
cd packages/apps/GameSpace

# 方式 A：打 patch（需与上游 GameSpace 提交接近）
git am "$PATCH/patches/0003-gamespace-super-destroyer-mode.patch"

# 方式 B：直接覆盖（推荐，若 git am 冲突）
cp -a "$PATCH/packages/apps/GameSpace/app/src/main/"* app/src/main/
```

### 2. SELinux

```bash
PATCH=/path/to/axionos-cerro-build-patches
# 将 system_app.te 中的规则合并进 sm8650-common，或：
cat "$PATCH/device/nubia/sm8650-common/sepolicy/vendor/system_app.te" \
  >> device/nubia/sm8650-common/sepolicy/vendor/system_app.te
# 若规则已存在则勿重复追加
```

确认 `device/nubia/sm8650-common/BoardConfigCommon.mk` 已包含：

`BOARD_VENDOR_SEPOLICY_DIRS += $(COMMON_PATH)/sepolicy/vendor`

### 3. 编译验证

```bash
m GameSpace -j$(nproc)
# 或整包
axion cerro va && ax -br -j10
```

### 4. 设备上验证

游戏空间 → 设置（齿轮）→ **超级破坏神模式** 区块 → 开关各项 → 进游戏 → 退出；再关闭各项后重试。

开启「高性能锁频 / 放宽温控」时会弹出风险确认对话框。
