# 安卓小组件

给 OPPO / ColorOS 等安卓手机用的桌面小组件集合，以后开发的小组件都放在这个仓库里。

## 小组件列表

### 澪（mio-companion）

澪的陪伴小组件：

- **2×2 方格**，大图铺满，底部半透明条显示状态文字
- **联网实时**：每 15 分钟拉取本仓库 `status/mio.json`，显示里面的图和一句话；澪更新状态文件后，桌面上自动跟着变
- **联网失败**：显示本地预置图 +「当前处于离线状态」
- **点一下**：打开 Muse App 聊天（包名 `com.facebook.aura`，没装则打开 https://muse.ai）

#### 安装方法

1. 下载 `mio-companion.apk` 并安装（OPPO 会提示未知来源，允许一次即可）
2. 长按桌面空白处 → 小组件 → 找到「澪」→ 拖到桌面
3. 在系统设置里给「澪」开启自启动和后台运行，刷新更及时

#### 更新在线状态

改 `status/mio.json` 的 `text`，换图时替换 `status/mio.jpg` 并同步更新 `status/mio.jpg.b64`
（小组件优先读 base64 文本版，兼容只能推送文本文件的通道），提交后小组件下次刷新即生效。

## 目录结构

- `mio-companion/` — 「澪」小组件 App 源码（纯原生 Java + AppWidgetProvider + RemoteViews）
- `status/` — 在线状态文件（`mio.json` / `mio.jpg` / `mio.jpg.b64`）
- `build.sh` — 手工构建脚本（aapt2 + javac + d8 + apksigner，不依赖 Gradle）
