# AxionOS / Lineage cerro 构建补丁集

适用于 **nubia Z60 Ultra（cerro）**，基于 `nubia-sm8650-devs` 设备树 + AxionOS/Lineage 23.2 类工作区。

## 补丁列表

| 编号 | 内容 | 说明 |
|------|------|------|
| 0001 | `device/nubia/cerro` product | 预装模块、overlay、`lineage_cerro.mk` 等（**首次整编**） |
| 0002 | `sm8650-common/vendor.prop` | `enableadvancedscan=false`，避免 duplicate sysprop |
| 0003 | `packages/apps/GameSpace` | **超级破坏神模式**（见 [GAMESPACE_SUPER_MODE.md](GAMESPACE_SUPER_MODE.md)） |

## 目录说明

| 路径 | 说明 |
|------|------|
| `patches/*.patch` | 可用 `git am` 应用的补丁 |
| `device/nubia/cerro/` | 设备树参考文件（overlay、prebuilts 定义等） |
| `device/nubia/sm8650-common/sepolicy/` | GameSpace 锁频所需 SELinux |
| `packages/apps/GameSpace/` | 超级破坏神相关源码完整副本 |
| [PREBUILT_APKS.md](PREBUILT_APKS.md) | 预装 APK 需自行放回（体积大） |
| [GAMESPACE_SUPER_MODE.md](GAMESPACE_SUPER_MODE.md) | 超级破坏神应用与验证步骤 |

## 不包含

- 状态栏 `ongoing_appops_dot_min_padding` 等 SystemUI 微调
- 根目录 / 预装 **KeyMapper**

## 快速应用（新 sync 后）

```bash
PATCH=/path/to/axionos-cerro-build-patches

cd device/nubia/cerro && git am "$PATCH/patches/0001-cerro-device-and-lineage_product.patch"
cp -a "$PATCH/device/nubia/cerro/overlay" ./
cp -a "$PATCH/device/nubia/cerro/prebuilts" ./

cd ../../sm8650-common && git am "$PATCH/patches/0002-sm8650-common-vendor-prop-enableadvancedscan.patch"
# 合并 sepolicy（见 GAMESPACE_SUPER_MODE.md）

cd <源码根>/packages/apps/GameSpace
cp -a "$PATCH/packages/apps/GameSpace/app/src/main/"* app/src/main/
```

编译：

```bash
. build/envsetup.sh && axion cerro va && ax -br -j10
```

## 推送到 GitHub

```bash
cd /path/to/axionos-cerro-build-patches
git add -A && git commit -m "描述你的改动"
git push origin main
```
