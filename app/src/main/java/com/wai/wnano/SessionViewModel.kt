package com.wai.wnano

import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import android.os.Build
import androidx.lifecycle.ViewModel
import com.watch.osmo.core.CameraInfo
import com.watch.osmo.core.CameraStatus
import com.watch.osmo.core.OsmoClient
import com.watch.osmo.net.TransferService
import com.watch.osmo.proto.MediaFile
import com.watch.osmo.store.FileSaver
import com.watch.osmo.ui.Haptics
import com.watch.osmo.ui.Prefs
import com.watch.osmo.ui.Thumbs
import com.watch.osmo.util.Diag
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import java.io.File

data class TransferRow(
    val name: String,
    val path: String,
    val total: Long,
    val done: Long = 0,
    val finished: Boolean = false
)

data class SessionUi(
    val state: OsmoClient.State = OsmoClient.State.IDLE,
    val status: String = "点「扫描相机」寻找 Osmo Nano",
    val cameras: List<CameraInfo> = emptyList(),
    val media: List<MediaFile> = emptyList(),
    val selected: Set<String> = emptySet(),
    val cameraStatus: CameraStatus? = null,
    val modelName: String = "",
    val hasMore: Boolean = false,
    val scanning: Boolean = false,
    val busy: Boolean = false,
    val transferring: Boolean = false,
    val transferRows: List<TransferRow> = emptyList(),
    val transferDone: Int = 0,
    val transferTotal: Int = 0,
    val transferSummary: String = "",
    val wifiEnabled: Boolean = false,
    val keepScreenOn: Boolean = true,
    val logText: String = "",
    val albumNote: String = ""
)

class SessionViewModel : ViewModel(), OsmoClient.Listener {
    private val _ui = MutableStateFlow(SessionUi())
    val ui: StateFlow<SessionUi> = _ui

    val thumbs = Thumbs()
    private var client: OsmoClient? = null
    private var appContext: Context? = null
    private var activity: Activity? = null

    fun attach(activity: Activity) {
        this.activity = activity
        this.appContext = activity.applicationContext
        Prefs.init(activity)
        Haptics.init(activity)
        thumbs.setTargetPx(Prefs.thumbPx())
        refreshWifi()
        _ui.update { it.copy(keepScreenOn = Prefs.keepScreenOn()) }
        if (client == null) {
            client = OsmoClient(activity.applicationContext, this)
            Diag.i("Wnano OsmoClient 已创建")
        }
    }

    fun refreshWifi() {
        val wm = appContext?.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        _ui.update { it.copy(wifiEnabled = wm?.isWifiEnabled == true) }
    }

    fun requiredPermissions(): Array<String> {
        val wanted = mutableListOf(
            android.Manifest.permission.ACCESS_FINE_LOCATION,
            android.Manifest.permission.ACCESS_COARSE_LOCATION,
            android.Manifest.permission.READ_EXTERNAL_STORAGE,
            android.Manifest.permission.WRITE_EXTERNAL_STORAGE
        )
        if (Build.VERSION.SDK_INT >= 31) {
            wanted += "android.permission.BLUETOOTH_SCAN"
            wanted += "android.permission.BLUETOOTH_CONNECT"
        }
        val ctx = appContext ?: return wanted.toTypedArray()
        return wanted.filter {
            ctx.checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }.toTypedArray()
    }

    fun scan(start: Boolean) {
        val c = client ?: return
        if (!start && c.isBusy) {
            c.cancelConnect()
            _ui.update { it.copy(busy = false, scanning = false, status = "已取消连接") }
            return
        }
        if (start) {
            refreshWifi()
            c.startScan()
        } else {
            c.stopScan()
        }
    }

    fun connect(camera: CameraInfo) {
        val c = client ?: return
        if (c.isBusy) {
            _ui.update { it.copy(status = "正在连接中，可点取消") }
            return
        }
        refreshWifi()
        if (!_ui.value.wifiEnabled) {
            _ui.update { it.copy(status = "请先打开手表 WLAN，用来加入相机热点") }
        }
        c.connect(camera)
    }

    fun disconnect() {
        client?.disconnect()
        _ui.update {
            it.copy(
                media = emptyList(),
                selected = emptySet(),
                cameraStatus = null,
                modelName = "",
                albumNote = "",
                status = "已断开"
            )
        }
    }

    fun refreshMedia() {
        client?.refreshMedia()
    }

    fun loadMore() {
        if (client?.loadMore() != true) {
            _ui.update { it.copy(hasMore = false) }
        }
    }

    fun toggleSelect(file: MediaFile) {
        _ui.update { state ->
            val next = state.selected.toMutableSet()
            if (!next.add(file.path)) next.remove(file.path)
            state.copy(selected = next)
        }
    }

    fun selectAll() {
        _ui.update { state ->
            if (state.selected.size == state.media.size) {
                state.copy(selected = emptySet())
            } else {
                state.copy(selected = state.media.map { it.path }.toSet())
            }
        }
    }

    fun downloadSelected() {
        val files = _ui.value.media.filter { it.path in _ui.value.selected }
        if (files.isEmpty()) {
            _ui.update { it.copy(albumNote = "没有选中任何文件") }
            return
        }
        val rows = files.map { TransferRow(it.name, it.path, it.sizeBytes) }
        _ui.update {
            it.copy(
                transferRows = rows,
                transferDone = 0,
                transferTotal = files.size,
                transferSummary = "",
                selected = emptySet()
            )
        }
        appContext?.let { TransferService.start(it) }
        client?.download(files)
    }

    fun cancelTransfers() {
        client?.cancelTransfers()
        appContext?.let { TransferService.stop(it) }
    }

    fun refreshLog() {
        _ui.update { it.copy(logText = Diag.tail(40) ?: "") }
    }

    fun cleanup() {
        val ctx = appContext ?: return
        if (_ui.value.transferring) {
            _ui.update { it.copy(logText = "传输进行中，先取消下载再清理") }
            return
        }
        val cache = FileSaver.clearCache(ctx)
        val logs = Diag.clearAll()
        Diag.i("已清理：缓存 ${cache / 1024} KB，日志 ${logs / 1024} KB")
        refreshLog()
    }

    fun setKeepScreenOn(value: Boolean) {
        Prefs.keepScreenOn(value)
        _ui.update { it.copy(keepScreenOn = value) }
        (activity as? MainActivity)?.applyKeepScreenOn(value || _ui.value.transferring)
    }

    fun setVibrate(value: Boolean) {
        Prefs.vibrate(value)
    }

    override fun onCleared() {
        thumbs.shutdown()
        client?.disconnect()
        super.onCleared()
    }

    override fun onState(state: OsmoClient.State, detail: String?) {
        val connecting = client?.isBusy == true && (
            state == OsmoClient.State.PAIRING || state == OsmoClient.State.WIFI ||
                state == OsmoClient.State.LINK || state == OsmoClient.State.LISTING
            )
        val transferring = state == OsmoClient.State.TRANSFERRING
        _ui.update {
            it.copy(
                state = state,
                status = detail?.takeIf { d -> d.isNotEmpty() } ?: it.status,
                scanning = state == OsmoClient.State.SCANNING,
                busy = connecting,
                transferring = transferring
            )
        }
        (activity as? MainActivity)?.applyKeepScreenOn(Prefs.keepScreenOn() || transferring)
        if (state == OsmoClient.State.IDLE || state == OsmoClient.State.ERROR) {
            appContext?.let { TransferService.stop(it) }
        }
    }

    override fun onCameras(cameras: List<CameraInfo>) {
        val nanos = cameras.filter { isOsmoNano(it) }
        _ui.update {
            it.copy(
                cameras = nanos,
                status = if (nanos.isEmpty()) "还没找到 Osmo Nano，确认相机已开机"
                else "找到 ${nanos.size} 台 Osmo Nano"
            )
        }
    }

    companion object {
        const val NANO_MODEL_ID = 0x0019

        fun isOsmoNano(camera: CameraInfo): Boolean {
            if (camera.modelId == NANO_MODEL_ID) return true
            val model = camera.modelName.orEmpty()
            val name = camera.name.orEmpty()
            return model.contains("Nano", ignoreCase = true) ||
                name.contains("nano", ignoreCase = true)
        }
    }

    override fun onCameraList(files: List<MediaFile>, status: CameraStatus?) {
        _ui.update {
            it.copy(
                media = files,
                cameraStatus = status,
                modelName = status?.modelName ?: it.modelName,
                hasMore = client?.hasMore() == true,
                albumNote = "",
                selected = emptySet()
            )
        }
        Diag.i("媒体列表 ${files.size} 项")
    }

    override fun onPageLoaded(added: List<MediaFile>, more: Boolean) {
        _ui.update {
            it.copy(
                media = it.media + added,
                hasMore = more,
                albumNote = if (!more) "已全部载入" else it.albumNote
            )
        }
    }

    override fun onTransfer(
        doneCount: Int,
        totalCount: Int,
        currentName: String?,
        bytesDone: Long,
        bytesTotal: Long
    ) {
        _ui.update { state ->
            val rows = state.transferRows.map { row ->
                if (row.name == currentName) row.copy(done = bytesDone, total = if (bytesTotal > 0) bytesTotal else row.total)
                else row
            }
            state.copy(
                transferRows = rows,
                transferDone = doneCount,
                transferTotal = totalCount,
                transferring = true
            )
        }
        val percent = if (bytesTotal > 0) ((bytesDone * 100) / bytesTotal).toInt() else 0
        appContext?.let {
            TransferService.update(it, currentName ?: "传输中", percent, false)
        }
    }

    override fun onTransferDone(ok: Int, failed: Int, summary: String?) {
        Haptics.confirm()
        _ui.update { state ->
            state.copy(
                transferring = false,
                transferDone = ok,
                transferSummary = summary ?: "完成 $ok · 失败 $failed",
                albumNote = if (failed > 0) "完成 $ok · 失败 $failed" else "已保存 $ok 个到相册",
                transferRows = state.transferRows.map { it.copy(finished = true) }
            )
        }
        appContext?.let {
            TransferService.update(it, summary ?: "传输结束", 100, true)
            TransferService.stop(it)
        }
    }

    override fun onError(message: String?) {
        Diag.e("客户端错误: $message")
        _ui.update {
            it.copy(
                status = message ?: "出错了",
                busy = false,
                scanning = false
            )
        }
    }

    override fun onLog(line: String?) {
        if (!line.isNullOrEmpty()) Diag.i(line)
    }
}

data class LocalMedia(
    val file: File,
    val video: Boolean,
    val excludedFromMediaStore: Boolean
)
