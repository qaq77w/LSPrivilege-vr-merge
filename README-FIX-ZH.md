# LSPrivilege v1.2 vr-merge 修复版

本仓库是 LSPrivilege 的 vr.ko 合并源码（相对基线见 `vr-merge.patch`，合并说明来自原始发布包），并附带重新构建、可安装的修复版 APK。

## 产物

- `dist/LSPrivilege-v1.2-vr-merge-extractorfix.apk`
  - arm64-v8a，Android debug 签名
  - 同时替换了 `libextract.so` 与 `liblsprivilege.so`
- `dist/offsets.conf`
  - 适用于 `6.6.57-android15-8-gda7e4eafe109-abogki418618663-4k`
  - `kernel_phys_load = 0xA8000000`
  - 含 `vr_guard`、`vr_sys_exit_tp`、`sys_exit_tp_funcs`
- `dist/offsets-fast.conf`
  - 同上，但缩短了成功路径上的固定等待
- `dist/SHA256SUMS`

## 修复内容

原始 v1.2 合并包中的两个原生 ELF 都出现了异常静态链接：虽然有 `/system/bin/linker64` 解释器，但没有 `DT_NEEDED` 的 `libc.so`、`libm.so`、`libdl.so`，进程启动即 `SIGSEGV`，退出码 139；甚至 `--help` 也会崩溃。

修复只涉及构建与打包：

1. 使用 Android NDK r29 sysroot、动态链接 bionic，重新编译 `liblsprivilege.so`
2. 使用同一 NDK sysroot、动态链接 bionic，重新编译提取器 `libextract.so`
3. 保持 `resources.arsc` 未压缩，使用 v2 签名重新打包 APK；保留原有 vr.ko 拆除代码与字段

两个库的 `readelf -d` 均可见 `libc.so`、`libm.so`、`libdl.so` 依赖，`--help` 可正常执行。源码逻辑未作修改。

## 安装说明

1. APK 使用新的 Android debug 证书签名。若手机上已有其他证书签名、包名相同的 LSPrivilege，需要先卸载；从早期修复版（同一调试密钥）升级可直接覆盖
2. 安装后进入“加载配置 → 导入 offsets.conf（v2）”，选择 `dist/offsets.conf` 或 `dist/offsets-fast.conf`
3. 若使用快速配置后重试次数增加，回退到 `offsets.conf`

## 构建环境说明

原 `.github/workflows/build.yml` 因当前 GitHub 上传令牌没有 `workflow` 权限，原样保留在 `ci/build.yml`；恢复 GitHub Actions 时可移回原路径。

- Rust 提取器：`aarch64-linux-android` 目标，启用 `http` feature，`-C target-feature=-crt-static`
- 原生库：`aarch64-linux-android35`，`-std=c++23 -fPIE -pie -pthread -flto -static-libstdc++`
- 打包：`zipalign -p 4`，`apksigner` v2

本仓库中的 APK 使用公开的调试密钥签名，仅用于调试/研究，不应视为正式发布签名。首次运行内核实验前请确认设备可恢复。
