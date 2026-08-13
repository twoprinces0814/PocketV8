# PocketV8 (老虎不发威)

Pocket fake engine sound simulator for Android.

## AI Assistance Disclosure
This project was developed with the assistance of large language models (e.g., AI coding assistants) under human supervision.
All code, structure, and decision-making were reviewed, edited, and finalized by the human author.
The author claims copyright over the compiled application and the specific expression of this software.

**License:** MIT License (see LICENSE file)
**Warranty:** Provided "as-is", without warranty of any kind.
**Responsibility:** Users are responsible for ensuring compliance with local laws and third-party licenses when using or redistributing this software.

---

# 老虎不发威

Android 端口袋声浪模拟器。

## AI 辅助声明
本项目在开发过程中使用了大语言模型（如 AI 编程助手）进行辅助，但所有代码、结构与最终决策均经人类作者审查、修改与定稿。
作者对本软件的编译产物及具体表达享有著作权。

**许可证：** MIT 许可证（详见 LICENSE 文件）
**免责：** 本软件按“原样”提供，不附带任何明示或暗示的担保。
**责任：** 使用者在使用或分发本软件时，须自行确保符合当地法律法规及第三方开源协议。

---

运动声浪模拟器 Demo —— 用手机 IMU 感知运动,实时合成声浪,经耳机/蓝牙播放。
原生实现:**Kotlin + Jetpack Compose** 负责界面与传感器,**C++ + Oboe** 负责低延迟实时音频合成。

## 已构建产物

```
pocketv8-debug.apk   # 14 MB, 含 arm64-v8a / armeabi-v7a / x86_64 三个 ABI
```

- package: `com.example.pocketv8`
- minSdk 24 / targetSdk 35 / versionName `1.0-demo`

## 目录结构

```
app/src/main/java/com/example/pocketv8/
  MainActivity.kt                 入口,承载 Compose
  ui/MainScreen.kt                横向选曲栏(HorizontalPager)+ 开始/停止 + 速度表 + Banner 占位
  viewmodel/MainViewModel.kt      状态(StateFlow)+ 串联传感器与音频
  sensor/MotionSensorManager.kt   IMU → 速度/throttle 估算(低通/积分/漂移抑制/限幅)
  audio/AudioEngine.kt            JNI 桥(轻量)
  audio/AudioForegroundService.kt 后台播放骨架(未启用)
app/src/main/cpp/
  oboe_synth.cpp                  Oboe AudioStreamCallback + JNI + 实时合成
  wavetable.cpp / .h              5 个预设的加法合成 wavetable + 振荡器
  CMakeLists.txt                  Oboe(prefab)+ log
env.sh                            把本地工具链(JDK/SDK/NDK)放到 PATH(无需 sudo)
tools/                            JDK 21 / Gradle 8.9 / Android SDK + NDK 27.2 + CMake 3.22.1(全部本地)
```

## 五种音色(预设)

| id | 名称 | 基频 | 特征 |
|----|------|------|------|
| 0 | V8 肌肉车 | 60 + v·5 | 谐波 1.0/0.5/0.3/0.2 |
| 1 | 超跑尖叫 | 80 + v·8 | 稀疏亮谐波 1.0/0/0.7/0/0.5/0/0.3 |
| 2 | 手扶拖拉机 | 50 + v·3 | 1.0/0.8/0/0.6 + 低频抖动 |
| 3 | 机器人脚步 | 40 + v·6 | 方波感 1.0/0.6/0.3 + 随速度的周期 click |
| 4 | 纽北赛车 | 70 + v·7 | 2–8 次谐波 0.4→0.1 线性递减 |

`v` = 实时估算速度(m/s,0–20)。切换预设:C++ 侧用 `atomic` 读取,**音频流不重启**,仅做一次快速增益压低防 click。

## 编译(已在本机 WSL 验证通过)

工具链全部装在 `./tools`,**不碰系统目录、不需要 sudo**。

```bash
cd /home/dev/git/tigernoroar
source ./env.sh            # JAVA_HOME / ANDROID_HOME / PATH 指向 ./tools
./gradlew assembleDebug    # 产出 app/build/outputs/apk/debug/app-debug.apk
```

从零重装工具链(若 `tools/` 被清空):见下方“工具链安装”。

### 工具链安装(可重现)

```bash
# 1) 便携 JDK 21(Temurin)
curl -L -o tools/dl/jdk.tar.gz \
  "https://api.adoptium.net/v3/binary/latest/21/ga/linux/x64/jdk/hotspot/normal/eclipse?project=jdk"
mkdir -p tools/jdk && tar -xzf tools/dl/jdk.tar.gz -C tools/jdk --strip-components=1

# 2) Gradle 8.9
curl -L -o tools/dl/gradle.zip https://services.gradle.org/distributions/gradle-8.9-bin.zip
mkdir -p tools/gradle && unzip -q tools/dl/gradle.zip -d tools/gradle-tmp \
  && mv tools/gradle-tmp/gradle-8.9/* tools/gradle/ && rm -rf tools/gradle-tmp

# 3) Android cmdline-tools
curl -L -o tools/dl/cmdline.zip \
  https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip
mkdir -p tools/android-sdk/cmdline-tools
unzip -q tools/dl/cmdline.zip -d tools/android-sdk/cmdline-tools
mv tools/android-sdk/cmdline-tools/cmdline-tools tools/android-sdk/cmdline-tools/latest

# 4) SDK 包(需要先 source ./env.sh,使 sdkmanager 能跑)
source ./env.sh
yes | sdkmanager --licenses
sdkmanager "platform-tools" "platforms;android-35" "build-tools;35.0.0" \
            "ndk;27.2.12479018" "cmake;3.22.1"

# 5) 生成 wrapper 并编译
./tools/gradle/bin/gradle wrapper --gradle-version 8.9 --distribution-type bin
./gradlew assembleDebug
```

## 真机测试

APK 是 debug 签名,手机需开启「USB 调试」并允许「未知来源安装」。

**方式 A —— adb 安装(推荐)**

```bash
source ./env.sh
adb devices                       # 确认设备在线
adb install -r pocketv8-debug.apk
```

**方式 B —— 直接拷贝安装**:把 `pocketv8-debug.apk` 传到手机,文件管理器点击安装。

**使用**:打开「老虎不发威」→ 左右滑动/点箭头选音色 → 点「开始」→ 握着手机**甩动**(像握方向盘/跑步那样),甩得越猛速度越高,声浪越高亢;点「停止」结束。建议插耳机或连蓝牙音箱。

### 运行时权限

- `BODY_SENSORS`:读取 IMU。Android 6+ 为危险权限,**首次点「开始」时系统会弹窗**,需允许。
- `BLUETOOTH_CONNECT`:连接蓝牙音频设备用(Android 12+ 运行时申请)。
- `FOGROUND_SERVICE*`:已声明,后台播放架构预留(本 Demo 未启用前台服务)。
- **无位置权限、无网络权限**,全部本地计算。

## 已知限制 / 后续

- 后台/锁屏播放:**架构已就位**(`AudioForegroundService` 骨架 + manifest),Demo 里音频在进程内随前台生命周期跑。
- 选曲栏为 5 格有限 pager(非无限循环);跨越边界时是瞬切,相邻是平滑滚动。
- 速度模型是 `v += |a|·dt` 的简化,只反映“运动剧烈度”,不区分方向——对甩手机这种玩法足够。
- 预留接口:`AudioEngine.setPremiumMode()`(内购)、底部 Banner 占位(广告)、C++ 注释里标了替换 **Superpowered SDK** 的位置。
- iOS:Oboe 是 Android 专属,移植需用 AudioUnit 重写音频后端(再考虑 UI)。

## 清理

```bash
./gradlew clean          # 清 app/build
rm -rf tools/ app/.cxx   # 彻底清工具链与 native 缓存(之后需重装)
```

## License

MIT License - 见 [LICENSE](LICENSE)。

> 注:`samples/`(不入仓库)仅本地用于生成 wavetable,不随仓库分发,也不在 MIT 授权范围内。
