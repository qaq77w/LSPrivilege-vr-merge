# GhostLock-vr.ko v1.2.3（原 LSPrivilege / GhostLock 分支）

本仓库是 **GhostLock 分支**：软件与源码由 **LSPrivilege** 改名为 **GhostLock-vr.ko**。为兼容已有安装，Android 包名 `org.lsposed.lsprivilege` 与内部库名保持不变；仓库仍提供可覆盖升级的 arm64 APK。

## 产物

- `dist/GhostLock-vr.ko-v1.2.3-arm64-v8a.apk`
  - arm64-v8a，Android debug 签名
  - 同时替换了 `libextract.so` 与 `liblsprivilege.so`
- `dist/SHA256SUMS`

## 修复内容

原始 v1.2 合并包中的两个原生 ELF 都出现了异常静态链接：虽然有 `/system/bin/linker64` 解释器，但没有 `DT_NEEDED` 的 `libc.so`、`libm.so`、`libdl.so`，进程启动即 `SIGSEGV`，退出码 139；甚至 `--help` 也会崩溃。

修复只涉及构建与打包：

1. 使用 Android NDK r29 sysroot、动态链接 bionic，重新编译 `liblsprivilege.so`
2. 使用同一 NDK sysroot、动态链接 bionic，重新编译提取器 `libextract.so`
3. 保持 `resources.arsc` 未压缩，使用 v2 签名重新打包 APK；保留原有 vr.ko 拆除代码与字段
4. 应用内“关于”的源码/许可证链接及配置文档链接全部改指向 `https://github.com/qaq77w/LSPrivilege-vr-merge`
5. 应用启动时读取本仓库最新 GitHub Release，发现比当前 `versionName` 更新的版本后显示可关闭、非强制的更新提醒；可在“关于”里关闭自动检查或手动检查
6. 内置 profile 包括 `6.6.57-android15-8-gda7e4eafe109-abogki418618663-4k`（`kernel_phys_load = 0xA8000000`）与新增的 `6.6.89-android15-8-g1f71897ac249-abogki467805059-4k`（`kernel_phys_load = null`，运行时回退），两者均带 `vr_guard.tracepoint_funcs = 72`
7. 针对 vivo 手机的 `vr.ko` 做更彻底的处理：除逐任务清理保护标记外，W1c 还会清零 `__tracepoint_sys_exit->funcs`，使 kill-on-syscall-exit 探针对现有任务及后续 fork 的新任务全局失效

两个库的 `readelf -d` 均可见 `libc.so`、`libm.so`、`libdl.so` 依赖，`--help` 可正常执行。应用内仓库/文档/许可证链接已指向本仓库；本次亦更新显示名称与说明，未改动攻击逻辑。

## 安装说明

1. APK 使用新的 Android debug 证书签名。若手机上已有其他证书签名、包名相同的 LSPrivilege，需要先卸载；从早期修复版（同一调试密钥）升级可直接覆盖
2. 内核 `6.6.57-android15-8-gda7e4eafe109-abogki418618663-4k` 与 `6.6.89-android15-8-g1f71897ac249-abogki467805059-4k` 已加入 App 内置 `kernel_profiles`，安装后可直接使用；其他内核仍用 App 内“解析本地镜像”生成。单独的 offsets.conf 不随仓库发布

## 发布新版本

1. 修改 `app/build.gradle.kts` 的 `appVersionName`（例如 `1.2.3`）
2. 推送源码后创建同名 GitHub Release，例如 tag 为 `v1.2.3`，并上传修复版 APK
3. 已安装应用启动时会检查 `/releases/latest`，对比 tag 中的版本号与自身 `versionName`；只有发现更高版本才提示

自动检查默认开启，保存在 `lsprivilege_prefs` 的 `auto_update_check` 项；“关于”页顶部的“更新”分组可关闭或立即手动检查。

## 构建环境说明

原 `.github/workflows/build.yml` 因当前 GitHub 上传令牌没有 `workflow` 权限，原样保留在 `ci/build.yml`；恢复 GitHub Actions 时可移回原路径。

- Rust 提取器：`aarch64-linux-android` 目标，启用 `http` feature，`-C target-feature=-crt-static`
- 原生库：`aarch64-linux-android35`，`-std=c++23 -fPIE -pie -pthread -flto -static-libstdc++`
- 打包：`zipalign -p 4`，`apksigner` v2

本仓库中的 APK 使用公开的调试密钥签名，仅用于调试/研究，不应视为正式发布签名。首次运行内核实验前请确认设备可恢复。
