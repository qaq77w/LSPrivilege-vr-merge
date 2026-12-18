# GhostLock-vr.ko

[中文](README_ZH.md)

> **GhostLock branch note**
>
> GhostLock-vr.ko is the renamed successor of [LSPrivilege](https://github.com/LSPosed/LSPrivilege); this repository is the GhostLock branch. The Android package ID `org.lsposed.lsprivilege` and internal library names are kept unchanged so existing installs can upgrade.
>
> Built-in profiles include **`6.6.57-android15-8-gda7e4eafe109-abogki418618663-4k`** (`kernel_phys_load = 0xA8000000`) and the newly added **`6.6.89-android15-8-g1f71897ac249-abogki467805059-4k`** (`kernel_phys_load = null`, runtime fallback), both with `vr_guard.tracepoint_funcs = 72` for vivo Android 15 kernels.
>
> This branch handles vivo's `vr.ko` more thoroughly: besides clearing the per-task tag, W1c zeroes `__tracepoint_sys_exit->funcs`, globally disarming the kill-on-syscall-exit probe for existing tasks and tasks forked afterwards.

GhostLock-vr.ko is a modular Android kernel privilege-escalation app for gaining temporary root on supported kernels and loading root managers such as KernelSU or APatch. It is designed to support multiple exploit backends rather than targeting a single vulnerability (currently shipping CVE-2026-43499, with additional backends planned).

## Use the app

1. Install a root manager APK from [KernelSU](https://github.com/tiann/KernelSU), [SukiSU Ultra](https://github.com/SukiSU-Ultra/SukiSU-Ultra), [BakaSU/ReSukiSU](https://github.com/Baka-SU/BakaSU), [KowSU](https://github.com/KOWX712/KernelSU), or [APatch](https://github.com/bmax121/APatch).
2. Install the GhostLock-vr.ko APK and open it.
3. Check that your kernel is supported, then tap **Run**.

Support requires an exact `uname -r` match. Check the [supported devices](docs/kernel_profiles/SUPPORTED_DEVICES.md) for your kernel build.

If Shizuku is enabled, start it with ADB before running GhostLock-vr.ko. Tap GhostLock-vr.ko's status card to grant access.

Any root manager that ships `libksud.so` or `libapd.so` provides `ksud`/`apd` for module loading. The built-in list (KernelSU, SukiSU Ultra, ReSukiSU, BakaSU, KowSU, APatch) is auto-detected, and other managers can be picked in **Settings → Root manager**. Without `ksud`/`apd`, W1/W2 still grant uid 0 but no module is loaded.

## Add a kernel profile

You can import a profile without rebuilding the app:

- **Parse OTA link** accepts a full OTA ZIP URL.
- **Parse local image** accepts `boot.img` and an optional `xbl_config.img`.
- **Import offsets.conf (v2)** accepts a HOCON profile. **Import offsets.json (v1)** converts an older JSON report in the app.

Extractor output is an unverified candidate. The app checks missing or invalid fields before execution. Generating a profile does not prove device support. See the [porting guide](docs/kernel_profiles/README.md) for validation and built-in registration.

See the [MediaTek guide](docs/kernel_profiles/MEDIATEK.md) for image-based address recovery and the rooted-device fallback.

## Command-line tools

<details>
<summary>Run the native binary with an exported profile</summary>

Requires the Android NDK, `make`, Gradle, and ADB. An adb shell run skips the app's seccomp bypass stage.

```sh
make -C src lsprivilege
./gradlew exportKernelProfiles
adb push build/native/lsprivilege /data/local/tmp/lsprivilege
adb push "build/kernel-profiles/<release>.bin" /data/local/tmp/profile.bin
adb shell chmod 755 /data/local/tmp/lsprivilege
adb shell /data/local/tmp/lsprivilege --load-prebuilt-profile /data/local/tmp/profile.bin
```

</details>

<details>
<summary>Build and run the offset extractor</summary>

Requires Rust. The extractor accepts a boot image, a full OTA ZIP, or an HTTP(S) URL.

```sh
(cd tools/extract_rs && cargo build --release)
build/extract/release/lsprivilege-extract boot.img --xbl-config xbl_config.img --format conf --out profile.conf
build/extract/release/lsprivilege-extract OTA.zip --format conf --out profile.conf
```

Import `profile.conf` in the app. Omit `--xbl-config` if you do not have that image. The extractor rejects a patched `remove_waiter()` with exit code `6`.

</details>

## Reference

- [Profile schema](docs/kernel_profiles/PROFILE_SCHEMA.md) and [execution defaults](docs/kernel_profiles/defaults.md)
- [Native core](src/core/README.md)
- [Add a component](docs/development/adding-a-component.md), [engineering rules](docs/development/engineering-standards.md), and [writing rules](docs/development/documentation-standards.md)

## Credits and license

Licensed under [Apache License 2.0](LICENSE). Based on:

- [YuKongA](https://github.com/YuKongA) — original GhostLock app author; the upstream project was later renamed to [LSPosed/LSPrivilege](https://github.com/LSPosed/LSPrivilege)
- [DONGDERS/Ghostlock-vr](https://github.com/DONGDERS/Ghostlock-vr) — GhostLock-vr fork whose `vr.ko` W1c and zstd work were merged into this branch
- [NebuSec/CyberMeowfia](https://github.com/NebuSec/CyberMeowfia)
- [JoinChang/ghostlock-oneplus](https://github.com/JoinChang/ghostlock-oneplus)
- [x-spy/CVE-2026-43499-popsicle](https://github.com/x-spy/CVE-2026-43499-popsicle)
