#!/bin/sh
# funagent CLI (fun) 安装脚本
# 用法: curl -sSL <server>/cli/install.sh | sh
set -e

BASE_URL="__BASE_URL__"
BINARY="fun"
INSTALL_DIR="/usr/local/bin"

echo "==> 从 ${BASE_URL} 安装 funagent CLI (${BINARY})"

# 识别操作系统
OS="$(uname -s)"
case "$OS" in
    Darwin) OS="darwin" ;;
    Linux)  OS="linux" ;;
    *) echo "不支持的操作系统: $OS" >&2; exit 1 ;;
esac

# 识别架构
ARCH="$(uname -m)"
case "$ARCH" in
    x86_64|amd64) ARCH="amd64" ;;
    arm64|aarch64) ARCH="arm64" ;;
    *) echo "不支持的架构: $ARCH" >&2; exit 1 ;;
esac

URL="${BASE_URL}/cli/bin/${OS}/${ARCH}"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

echo "==> 下载 ${URL}"
if command -v curl >/dev/null 2>&1; then
    curl -fsSL "$URL" -o "$TMP/$BINARY"
elif command -v wget >/dev/null 2>&1; then
    wget -qO "$TMP/$BINARY" "$URL"
else
    echo "需要 curl 或 wget" >&2; exit 1
fi

chmod +x "$TMP/$BINARY"

echo "==> 安装到 ${INSTALL_DIR}/${BINARY}"
if [ -w "$INSTALL_DIR" ]; then
    mv "$TMP/$BINARY" "$INSTALL_DIR/$BINARY"
else
    echo "    需要管理员权限写入 ${INSTALL_DIR}"
    sudo mv "$TMP/$BINARY" "$INSTALL_DIR/$BINARY"
fi

echo ""
echo "==> 安装完成:"
"$INSTALL_DIR/$BINARY" --version || true
echo ""
echo "先登录: ${BINARY} login --endpoint ${BASE_URL}"
echo "查看帮助: ${BINARY} --help"
