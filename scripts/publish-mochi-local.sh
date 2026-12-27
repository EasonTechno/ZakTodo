#!/usr/bin/env bash
# 将上游 mochi-compose（main 分支，含 0.7.1 新增的 message-bubble / composer-bar /
# expandable-text / stat / markdown 等组件）发布为 0.7.1 到本地 Maven 仓库（~/.m2）。
#
# 背景：任务指定依赖 io.github.feice11:mochi-compose:0.7.1，但截至 2026-12-26
# Maven Central 上最新公开版本是 0.7.0（0.7.1 的 POM 返回 404，GitHub 也没有 v0.7.1 tag）。
# 为了 100% 使用 mochi 官方源码组件（而不是退回 0.7.0 的旧 API 或自写 UI），
# 本脚本从上游固定 commit 构建并发布到 mavenLocal，app 的 settings.gradle.kts 已包含 mavenLocal()。
set -euo pipefail

MOCHI_REPO="${MOCHI_REPO:-https://github.com/feice11/mochi-compose.git}"
MOCHI_COMMIT="${MOCHI_COMMIT:-b3dd732df88efa3c50ee420a329669eb7a5c3c9f}"
VERSION="${MOCHI_VERSION:-0.7.1}"
WORK_DIR="${MOCHI_WORK_DIR:-$(mktemp -d /tmp/mochi-publish.XXXXXX)}"
GRADLE_BIN="${GRADLE_BIN:-gradle}"

if [ ! -d "$WORK_DIR/.git" ]; then
  git clone "$MOCHI_REPO" "$WORK_DIR"
fi
git -C "$WORK_DIR" fetch --all --tags || true
git -C "$WORK_DIR" checkout "$MOCHI_COMMIT"

# 本机网络下 repo.maven.apache.org 偶发 TLS 重置，用镜像 init script 兜底；不影响构建产物内容。
INIT_SCRIPT="$(mktemp /tmp/mochi-mirror.XXXXXX.gradle)"
cat > "$INIT_SCRIPT" <<'EOF'
beforeSettings { settings ->
    settings.pluginManagement.repositories {
        maven { url = uri('https://maven.aliyun.com/repository/gradle-plugin') }
        maven { url = uri('https://maven.aliyun.com/repository/public') }
        maven { url = uri('https://maven-central.storage-download.googleapis.com/maven2/') }
        google()
        gradlePluginPortal()
        mavenCentral()
    }
    settings.dependencyResolutionManagement.repositories {
        maven { url = uri('https://maven.aliyun.com/repository/public') }
        maven { url = uri('https://maven-central.storage-download.googleapis.com/maven2/') }
        google()
        mavenCentral()
    }
}
EOF

echo "==> Publishing mochi-compose / mochi-icons / mochi-markdown / mochi-ios $VERSION from $MOCHI_COMMIT"
cd "$WORK_DIR"
"$GRADLE_BIN" -I "$INIT_SCRIPT" "-PVERSION_NAME=$VERSION" -Dorg.gradle.jvmargs=-Xmx5g --console=plain \
  :mochi-compose:publishToMavenLocal \
  :mochi-icons:publishToMavenLocal \
  :mochi-markdown:publishToMavenLocal \
  :mochi-ios:publishToMavenLocal

echo "==> Done. Artifacts in ~/.m2/repository/io/github/feice11/"
ls "$HOME/.m2/repository/io/github/feice11/" || true
