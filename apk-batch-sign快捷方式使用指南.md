# APK批量对齐和签名工具快捷方式使用指南

## 📋 概述

成功为您的APK批量对齐和签名脚本创建了全局可执行的快捷方式。现在您可以在任何目录下直接使用 `apk-batch-sign` 命令，无需再输入冗长的完整路径。

## 🚀 快捷方式信息

- **快捷方式名称**: `apk-batch-sign`
- **安装位置**: `/Users/seachal/.local/bin/apk-batch-sign`
- **原始脚本**: `/Users/seachal/DevelopmentEnvironment/Android/sdk/build-tools/30.0.3/batch_align_sign.sh`
- **脚本功能**: APK文件批量对齐和签名处理

## 📖 使用方法

### 基本用法

```bash
# 在任何目录下直接执行
apk-batch-sign
```

### 使用示例

```bash
# 切换到任意目录
cd /tmp

# 直接执行APK签名脚本
apk-batch-sign

# 或者在您的Android项目目录下
cd ~/Documents/SeachalGit/Android/Seachal_Android_Demos
apk-batch-sign
```

## ✅ 快捷方式特性

1. **全局可用**: 在任何目录下都可以执行
2. **路径检查**: 自动验证原始脚本是否存在
3. **权限检查**: 自动验证原始脚本是否具有执行权限
4. **参数传递**: 支持传递所有原始脚本参数
5. **错误处理**: 提供详细的错误信息和解决建议

## 🔧 技术实现

### 快捷方式脚本内容

```bash
#!/bin/bash

# APK批量对齐和签名工具快捷方式
# 原始脚本位置: /Users/seachal/DevelopmentEnvironment/Android/sdk/build-tools/30.0.3/batch_align_sign.sh
# 使用方法: apk-batch-sign

# 定义原始脚本的完整路径
ORIGINAL_SCRIPT="/Users/seachal/DevelopmentEnvironment/Android/sdk/build-tools/30.0.3/batch_align_sign.sh"

# 检查原始脚本是否存在
if [ ! -f "$ORIGINAL_SCRIPT" ]; then
    echo "错误：原始脚本文件不存在：$ORIGINAL_SCRIPT"
    echo "请检查原始脚本路径是否正确"
    exit 1
fi

# 检查原始脚本是否有执行权限
if [ ! -x "$ORIGINAL_SCRIPT" ]; then
    echo "错误：原始脚本没有执行权限：$ORIGINAL_SCRIPT"
    echo "请执行: chmod +x $ORIGINAL_SCRIPT"
    exit 1
fi

# 执行原始脚本，传递所有参数
exec "$ORIGINAL_SCRIPT" "$@"
```

### PATH环境变量

快捷方式安装在 `/Users/seachal/.local/bin/` 目录下，该目录已包含在您的PATH环境变量中，确保全局可访问。

## 🔍 验证安装

### 检查快捷方式是否正确安装

```bash
# 查看快捷方式位置
which apk-batch-sign
# 输出: /Users/seachal/.local/bin/apk-batch-sign

# 查看快捷方式权限
ls -la /Users/seachal/.local/bin/apk-batch-sign
# 输出: -rwxr-xr-x@ 1 seachal staff 890 Sep 5 09:47 /Users/seachal/.local/bin/apk-batch-sign
```

### 测试快捷方式功能

```bash
# 在任意目录下测试
cd /tmp
apk-batch-sign
# 应该能正常运行APK批量处理脚本
```

## 🛠️ 故障排除

### 常见问题及解决方案

1. **命令未找到**
   ```bash
   # 检查PATH环境变量
   echo $PATH | grep -o '/Users/seachal/.local/bin'
   
   # 如果没有输出，手动添加到PATH
   echo 'export PATH="$HOME/.local/bin:$PATH"' >> ~/.zshrc
   source ~/.zshrc
   ```

2. **权限问题**
   ```bash
   # 确保快捷方式有执行权限
   chmod +x /Users/seachal/.local/bin/apk-batch-sign
   ```

3. **原始脚本移动或删除**
   ```bash
   # 如果原始脚本位置发生变化，编辑快捷方式
   nano /Users/seachal/.local/bin/apk-batch-sign
   # 修改ORIGINAL_SCRIPT变量为新的路径
   ```

## 📚 其他说明

### 原始脚本功能
- 批量处理APK文件的对齐和签名
- 输入目录：`/Users/seachal/Xkw/JiaGu/input`
- 输出目录：`/Users/seachal/Xkw/JiaGu/output`
- 发布包目录：`/Users/seachal/Xkw/JiaGu/output/发布包`

### 脚本依赖工具
- `zipalign`: APK对齐工具
- `apksigner`: APK签名工具
- 密钥库文件：`/Users/seachal/Documents/SeachalGit/Working-Stage/Xkw/XKW-Frontend/zxxk/app/zxxk.jks`

## 🎉 总结

现在您可以：
✅ 在任何目录下直接使用 `apk-batch-sign` 命令  
✅ 无需记住或输入复杂的脚本路径  
✅ 享受便捷的APK批量处理体验  

---

*创建时间：2025年1月9日*  
*作者：资深全栈工程师*

