# MediaCodec 视频解码

## 这块知识到底在学什么

你在页面上看到的是：选择一个视频，然后画面显示到 `SurfaceView`。

底层真正发生的是一条完整的视频解码链路：

```text
本地视频文件
  -> MediaExtractor 打开容器
  -> 找到视频轨 Track
  -> 一包包读取压缩数据 Sample
  -> MediaCodec 解码成画面
  -> SurfaceView 显示画面
```

大白话说：视频文件像一个快递箱，`MediaExtractor` 负责拆箱，`MediaCodec` 负责把压缩后的视频包裹解开，`SurfaceView` 负责把解出来的画面贴到屏幕上。

## 对应代码位置

- 页面入口：`app/src/main/java/com/example/medialearn/MediaCodecVideoDecodeActivity.kt`
- 解码逻辑：`app/src/main/java/com/example/medialearn/data/media/AndroidVideoSurfaceDecoder.kt`
- 页面布局：`app/src/main/res/layout/activity_media_codec_video_decode.xml`

`Activity` 只负责选择文件、等待 `SurfaceView` 准备好、显示状态和停止解码。真正的解封装、解码和资源释放放在 `AndroidVideoSurfaceDecoder` 里。

## 关键概念

### 1. 容器不是编码格式

MP4、MKV 这类文件是容器，像快递箱。

H.264、H.265 是视频编码格式，像箱子里真正压缩过的视频内容。

所以不能简单说“这个 MP4 就是 H.264”。更准确的说法是：这个 MP4 容器里可能有一条 H.264 或 H.265 视频轨。

### 2. MediaExtractor 负责拆箱

`MediaExtractor` 不解码，也不显示，它只负责打开媒体文件，并从里面找出轨道。

核心代码：

```kotlin
extractor = MediaExtractor().apply {
    setDataSource(context, uri, null)
}
```

大白话：把你选的视频文件交给拆箱工具，让它看清楚里面有什么。

找到视频轨后：

```kotlin
extractor.selectTrack(videoTrack.index)
```

大白话：箱子里可能有视频、音频、字幕。当前阶段只拿视频这一层。

### 3. Track 是轨道，Sample 是一包数据

轨道可以理解成不同的数据通道：

- 视频轨：画面的压缩数据。
- 音频轨：声音的压缩数据。
- 字幕轨：字幕文本和时间。

`sample` 是从某条轨道里一次读出来的一小包数据。

当前页面读取视频 sample：

```kotlin
val sampleSize = extractor.readSampleData(inputBuffer, 0)
val presentationTimeUs = extractor.sampleTime
```

这里读到的仍然是压缩数据，通常是 H.264/H.265，还不是能直接显示的画面。

读完一包后要调用：

```kotlin
extractor.advance()
```

大白话：这一包已经处理完了，请给我下一包。如果忘记调用，就会一直停在同一包数据。

### 4. MediaCodec 负责解码

`MediaCodec` 是 Android 系统提供的编解码器入口。

当前页面根据视频轨 MIME 创建解码器：

```kotlin
codec = MediaCodec.createDecoderByType(videoTrack.mimeType).apply {
    configure(videoTrack.format, surface, null, 0)
    start()
}
```

大白话：告诉系统“我要解这种格式的视频”，并把解码后的画面交给这个 `Surface` 显示。

解码过程分两步：

```text
dequeueInputBuffer -> queueInputBuffer
dequeueOutputBuffer -> releaseOutputBuffer
```

输入侧：

```kotlin
val inputIndex = codec.dequeueInputBuffer(DEQUEUE_TIMEOUT_US)
val inputBuffer = codec.getInputBuffer(inputIndex)
codec.queueInputBuffer(...)
```

大白话：先向解码器要一个空入口，把一包压缩 sample 塞进去。

输出侧：

```kotlin
val outputIndex = codec.dequeueOutputBuffer(bufferInfo, DEQUEUE_TIMEOUT_US)
codec.releaseOutputBuffer(outputIndex, true)
```

`releaseOutputBuffer(outputIndex, true)` 里的 `true` 很关键，表示把这一帧提交给 `Surface` 显示。如果传 `false`，解码器处理了数据，但不会画到屏幕上。

### 5. SurfaceView 是解码器的画布

`SurfaceView` 背后有一个独立的 `Surface`。视频、相机预览、游戏这类高频画面通常会用它。

当前页面必须等 `surfaceCreated` 后才能开始解码：

```kotlin
override fun surfaceCreated(holder: SurfaceHolder) {
    currentSurface = holder.surface
    playWhenSurfaceReady()
}
```

大白话：画布还没铺好，就不能让解码器往上画。

页面离开或 `Surface` 销毁时必须停止解码：

```kotlin
override fun surfaceDestroyed(holder: SurfaceHolder) {
    currentSurface = null
    stopDecode("Surface 已销毁，解码器资源已释放")
}
```

如果 `SurfaceView` 放在滚动容器里，部分机型可能出现解码器已经在渲染但画面黑屏的问题。当前页面把 `SurfaceView` 放在固定区域，就是为了减少这种显示层问题。

### 6. PTS 控制帧什么时候显示

PTS 是 `Presentation Time Stamp`，表示这一帧应该在什么时候显示。

如果不管 PTS，解码器可能一口气把视频很快跑完。用户看到的就不是正常播放，而是画面飞速闪过。

当前页面做了一个最小版同步：

```kotlin
val targetMs = startMs + presentationTimeUs / 1000
while (!stopRequested) {
    val delayMs = targetMs - System.currentTimeMillis()
    if (delayMs <= 0) break
    Thread.sleep(delayMs.coerceAtMost(MAX_FRAME_SLEEP_MS))
}
```

大白话：如果这一帧来早了，就等一等；到了它该出现的时间，再提交给 `SurfaceView`。

这只是学习版同步。完整播放器通常会以音频时钟为主，因为人对声音卡顿更敏感，画面可以稍微追赶声音。

### 7. 生命周期和资源释放

`MediaExtractor` 和 `MediaCodec` 背后占用系统资源，不是普通对象。它们可能占用：

- 文件句柄
- 硬件解码器
- Surface 连接
- 后台线程

所以无论成功、失败、退出页面，都要释放：

```kotlin
finally {
    releaseCodec(codec)
    extractor?.release()
}
```

大白话：只要打开过解码机器，最后就要关机；不能因为中途出错就把机器晾在那里。

## 当前页面还没做什么

这个页面是最小视频解码实验，故意没有做完整播放器能力：

- 不播放音频。
- 不支持暂停和继续。
- 不支持进度条。
- 不支持 seek。
- 不处理音视频同步。
- 不做完整播放状态机。

这样设计是为了先把一条最核心的链路学清楚：压缩视频 sample 怎么通过 `MediaCodec` 变成屏幕上的画面。

## 常见误区

- 误区：`SurfaceView` 会自己播放视频。
  - 更准确：`SurfaceView` 只显示画面，解封装和解码都不是它做的。
- 误区：`MediaExtractor` 能把画面解出来。
  - 更准确：它只拆出压缩 sample，解码要交给 `MediaCodec`。
- 误区：解码越快越好。
  - 更准确：播放要按 PTS 控制节奏，否则视频会飞速跑完。
- 误区：页面退出后系统会自动处理一切。
  - 更准确：`MediaCodec.release()` 和 `MediaExtractor.release()` 必须明确调用。

## 复习问题

1. MP4、H.264、MediaExtractor、MediaCodec、SurfaceView 分别是什么角色？
2. 为什么要先 `selectTrack` 再 `readSampleData`？
3. `readSampleData` 读出来的数据为什么不能直接显示？
4. `releaseOutputBuffer(outputIndex, true)` 里的 `true` 代表什么？
5. 为什么必须等 `surfaceCreated` 后再开始解码？
6. PTS 解决了什么问题？
7. 页面退出时为什么一定要释放 `MediaCodec`？

## 下一步学习建议

下一块大知识建议学：**音频解码与 AudioTrack 播放**。

目标是从同一个媒体文件里读取音频轨，把 AAC 这类压缩音频解码成 PCM，再用 `AudioTrack` 播放出来。学完后再进入音视频同步。

