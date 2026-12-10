# 酒馆助手

在安卓 App 里打开同一台手机上运行的 SillyTavern。先在 Termux 里运行：

```sh
cd ~/SillyTavern
bash start.sh
```

然后打开「酒馆助手」。如果无法访问酒馆，确认 Termux 仍在运行后点「重试」。

- 点「朗读」或在外接键盘上按 Ctrl+J，朗读当前聊天最新一条已完成的 AI 回复。再次操作停止。
- 点「调暗」降低当前 App 的屏幕亮度，再点「恢复亮度」。
- 朗读使用安卓文字转语音服务。中文需要设备上的语音引擎提供中文语音。

## 构建 APK

把这个项目推到 GitHub 后，推送和手动运行 **Actions → Build Android APK** 都会触发构建。成功后从该次运行的 **Artifacts → tavern-debug** 下载并解压 APK。

具备 JDK 17 和 Android SDK 35 的构建机上，也可以运行：

```sh
./gradlew :app:assembleDebug :app:lintDebug
```

APK 在 `app/build/outputs/apk/debug/app-debug.apk`。项目最低支持 Android 8.0。朗读的消息提取基于 SillyTavern 1.19.1，升级酒馆后请重新验证。
