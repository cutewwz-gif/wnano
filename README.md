# Wnano

**目前仅适配 OPPO Watch X3 Mini（OWW263 / OWW264）。** 其他手表、手机和 Wear OS 设备未适配。

把 Osmo Nano 里的照片和视频下载到 OPPO Watch X3 Mini。流程是：扫描 Nano → 配对 → 加入相机热点 → 浏览媒体 → 下载到手表。

协议实现来自 [ZGH271050/DJI-Mimo-watch-app](https://github.com/ZGH271050/DJI-Mimo-watch-app)（MIT），其上游为 [KonradIT/osmosis](https://github.com/KonradIT/osmosis)（MIT）。

## 这台表

- 目前仅适配 OPPO Watch X3 Mini：OWW263 / OWW264，ColorOS Watch 16，Android 11，466×466 圆屏
- `minSdk 30` / `targetSdk 30`，只打包 `armeabi-v7a`
- 不依赖手机。连相机时需要打开手表 WLAN，用来加入 Nano 自己的热点。
- 其他型号手表未做适配，不要当作通用 Wear OS 应用安装。

## 构建

```powershell
.\gradlew.bat :app:assembleRelease
adb install -r app\build\outputs\apk\release\app-release.apk
```

下载的照片会先压到长边 466 再写入 `DCIM/Wnano/`，写完后会通知媒体库。手表屏幕是 466，不保存相机原图。手表相册按共享存储全局扫描。

## 给其他应用的照片接口

其他手表应用（例如手表 AI）可以按拍摄时间取相册照片。序号从 1 开始，1 是最新一张。返回的是压缩后的 JPEG。

列出相册：

```kotlin
contentResolver.query(
    Uri.parse("content://com.wai.wnano.provider/photos"),
    null, null, null, null
)
```

读取第 N 张压缩图：

```kotlin
val uri = Uri.parse("content://com.wai.wnano.provider/photo/1?maxEdge=466&quality=70")
// 默认只取 DCIM/Wnano 里从 Nano 下载的照片。要扫整表相册时加 scope=all
contentResolver.openInputStream(uri)?.use { input ->
    val jpeg = input.readBytes()
}
```

- `photo/1`：最新一张
- `photo/2`：第二新
- `maxEdge`：长边像素，默认 466，最大 466
- `quality`：JPEG 质量，默认 70
- `scope=wnano`：默认，只取 `DCIM/Wnano` 里从 Nano 下载的照片
- `scope=all`：手表共享存储全局扫描

调用方 `targetSdk` 30 及以上时，要在自己的 manifest 里声明：

```xml
<queries>
    <package android:name="com.wai.wnano" />
</queries>
```

这台表在 Wnano 进程已被系统收掉时，会拦截其他应用直接拉起 ContentProvider。这时先启动：

```kotlin
startActivity(Intent("com.wai.wnano.action.WAKE").setPackage("com.wai.wnano"))
```

等进程起来后再读 `photo/1`。调用示例：

```kotlin
fun readNewestPhoto(context: Context): ByteArray {
    val uri = Uri.parse("content://com.wai.wnano.provider/photo/1?maxEdge=466&quality=70")
    fun read(): ByteArray? = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
    read()?.let { return it }
    context.startActivity(
        Intent("com.wai.wnano.action.WAKE")
            .setPackage("com.wai.wnano")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
    Thread.sleep(800)
    return read() ?: error("读不到 Wnano 照片")
}
```

排序优先 EXIF 拍摄时间，其次文件名时间，再次文件修改时间。
