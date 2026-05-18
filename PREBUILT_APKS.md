# 预装 APK（未纳入 Git）

`Android.bp` 已包含，但 **APK 二进制未上传**（合计约 550MB+，超出常规 Git 仓库体量）。

在编译前，请将下列文件放到 `device/nubia/cerro/prebuilts/apps/` 对应目录（可从原 `AxionOS_Z60U` 树复制，或自行准备同包名可替换版本）：

| 模块 | 路径 |
|------|------|
| GboardPrebuilt | `Gboard/Gboard.apk` |
| ViaBrowserPrebuilt | `Via/Via.apk` |
| AndroidSystemWebViewPrebuilt | `WebView/AndroidSystemWebView.apk` |
| AGCPrebuilt | `AGC/AGC8.7.250.apk` |

从旧工作区一次性复制示例：

```bash
SRC=/home/rong/AxionOS_Z60U/device/nubia/cerro/prebuilts/apps
DST=device/nubia/cerro/prebuilts/apps   # 相对你的 repo sync 根目录

mkdir -p "$DST/Gboard" "$DST/Via" "$DST/WebView" "$DST/AGC"
cp "$SRC/Gboard/Gboard.apk" "$DST/Gboard/"
cp "$SRC/Via/Via.apk" "$DST/Via/"
cp "$SRC/WebView/AndroidSystemWebView.apk" "$DST/WebView/"
cp "$SRC/AGC/AGC8.7.250.apk" "$DST/AGC/"
```

删除完整源码树之前，务必先备份此目录或确认 GitHub 上另有 APK 存档。
