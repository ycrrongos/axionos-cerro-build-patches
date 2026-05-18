# AxionOS / Lineage cerro 首次整编修复补丁

本仓库只保存 **第一次 `ax -br` 整编能通过** 时与设备树相关的改动，**不包含** 后续功能（GameSpace 超级破坏神、状态栏隐私占位微调、KeyMapper 预装等）。

适用机型：**nubia Z60 Ultra（cerro）**，基于 `nubia-sm8650-devs` 设备树 + AxionOS/Lineage 23.2 类工作区。

## 包含内容

| 路径 | 说明 |
|------|------|
| `patches/0001-cerro-device-and-lineage_product.patch` | `device.mk`：预装模块声明、overlay、`PRODUCT_PACKAGES_REMOVE`；`lineage_cerro.mk`：Axion 元数据与 userdebug 指纹 |
| `patches/0002-sm8650-common-vendor-prop-enableadvancedscan.patch` | `sm8650-common/vendor.prop`：`enableadvancedscan=false`（**全树只能定义一次**，勿在 `cerro/vendor.prop` 重复） |
| `device/nubia/cerro/prebuilts/apps/Android.bp` | Gboard / Via / WebView / AGC 的 `android_app_import` 定义 |
| `device/nubia/cerro/overlay/` | `FrameworkResCerro`、`SettingsProviderResCerro`、`SystemUIResCerro`（仅 RRO 骨架，无状态栏 dimen 覆盖） |
| `device/nubia/cerro/device.mk` / `lineage_cerro.mk` | 合并后的参考副本（也可只用 patch 打在原仓库上） |
| `PREBUILT_APKS.md` | 预装 APK 需自行放回的路径说明（体积大，未进 Git） |

## 不包含（在完整源码树的其他 project 里）

- `packages/apps/GameSpace` 超级破坏神 / 锁频 / 过热保护
- `device/nubia/sm8650-common/sepolicy/vendor/system_app.te`（GameSpace 写 sysfs）
- `SystemUIResCerro` 的 `ongoing_appops_dot_min_padding` 等状态栏微调
- 根目录 `keymapper.apk` 预装

## 如何应用到新同步的源码树

假设已 `repo sync`，且设备树路径与 Lineage 一致。

### 1. 设备树 project

```bash
cd device/nubia/cerro
git am /path/to/axionos-cerro-build-patches/patches/0001-cerro-device-and-lineage_product.patch

# 未跟踪文件：overlay、prebuilts
cp -a /path/to/axionos-cerro-build-patches/device/nubia/cerro/overlay ./
cp -a /path/to/axionos-cerro-build-patches/device/nubia/cerro/prebuilts ./

# 按 PREBUILT_APKS.md 放回各 APK
```

```bash
cd device/nubia/sm8650-common
git am /path/to/axionos-cerro-build-patches/patches/0002-sm8650-common-vendor-prop-enableadvancedscan.patch
```

### 2. 编译（AxionOS）

```bash
cd <源码根>
export PATH="${HOME}/bin:${PATH}"
. build/envsetup.sh
axion cerro va
ax -br -j10
```

## 推送到你自己的 GitHub

```bash
cd /home/rong/axionos-cerro-build-patches
git init
git add -A
git commit -m "cerro: first successful build patches for AxionOS"
# 在 GitHub 新建空仓库后：
git remote add origin https://github.com/<你的用户名>/axionos-cerro-build-patches.git
git branch -M main
git push -u origin main
```

## 删除本地完整 AxionOS 源码（确认已推送备份后）

```bash
# 约数百 GB，不可恢复
rm -rf /home/rong/AxionOS_Z60U
```

若使用 `repo`，也可在父目录删除整个工作区目录。
