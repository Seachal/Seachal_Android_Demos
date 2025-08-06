#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
平板横屏适配dimens生成脚本
设计稿基准: 2732px (横屏宽度)
目标适配: sw1366dp-land (平板横屏最小宽度 1366dp)
转换公式: dp = px * 1366 / 2732 = px * 0.5
"""

def generate_tablet_dimens():
    """生成平板适配的dimens值"""
    
    # 生成从1到2000的所有px值对应的dp值
    dimens_content = []
    dimens_content.append('<?xml version="1.0" encoding="utf-8"?>')
    dimens_content.append('<resources>')
    dimens_content.append('    <!-- 平板横屏适配 - 基于2732px设计稿 -->')
    dimens_content.append('    <!-- 转换公式: dp = px * 1366 / 2732 = px * 0.5 -->')
    dimens_content.append('')
    
    # 负值
    dimens_content.append('    <!-- 负值尺寸 -->')
    for i in range(1, 101):
        dp_value = round(i * 0.5, 2)
        dimens_content.append(f'    <dimen name="dp_neg_px_{i}">-{dp_value}dp</dimen>')
    
    dimens_content.append('')
    
    # 正值
    dimens_content.append('    <!-- 正值尺寸 -->')
    for i in range(1, 2001):
        dp_value = round(i * 0.5, 2)
        dimens_content.append(f'    <dimen name="dp_px_{i}">{dp_value}dp</dimen>')
    
    dimens_content.append('')
    
    # 文字大小
    dimens_content.append('    <!-- 文字大小适配 -->')
    text_sizes = [10, 12, 14, 16, 18, 20, 22, 24, 26, 28, 30, 32, 34, 36, 40, 44, 48, 60, 72, 96]
    for size in text_sizes:
        sp_value = round(size * 0.5, 2)
        dimens_content.append(f'    <dimen name="sp_px_{size}">{sp_value}sp</dimen>')
    
    dimens_content.append('')
    
    # 平板专用组件尺寸
    dimens_content.append('    <!-- 平板专用组件尺寸 -->')
    dimens_content.append('    <dimen name="tablet_margin_horizontal">30.00dp</dimen>')
    dimens_content.append('    <dimen name="tablet_margin_vertical">20.00dp</dimen>')
    dimens_content.append('    <dimen name="tablet_content_padding">25.00dp</dimen>')
    dimens_content.append('    <dimen name="tablet_button_height">50.00dp</dimen>')
    dimens_content.append('    <dimen name="tablet_toolbar_height">60.00dp</dimen>')
    dimens_content.append('    <dimen name="tablet_card_corner_radius">10.00dp</dimen>')
    dimens_content.append('    <dimen name="tablet_dialog_width">600.00dp</dimen>')
    dimens_content.append('    <dimen name="tablet_dialog_max_width">800.00dp</dimen>')
    dimens_content.append('    <dimen name="tablet_content_max_width">1000.00dp</dimen>')
    dimens_content.append('')
    dimens_content.append('</resources>')
    
    return '\n'.join(dimens_content)

def generate_conversion_reference():
    """生成转换对照表"""
    reference = []
    reference.append('# 平板横屏适配转换对照表\n')
    reference.append('## 基本信息')
    reference.append('- 设计稿基准: 2732px (横屏宽度)')
    reference.append('- 适配目标: sw1366dp-land')
    reference.append('- 转换公式: dp = px * 1366 / 2732 = px * 0.5\n')
    
    reference.append('## 常用尺寸对照')
    reference.append('| 设计稿px | 适配dp | 用途说明 |')
    reference.append('|---------|--------|---------|')
    
    common_sizes = [
        (1, 0.5, '最小间距'),
        (2, 1.0, '细线条'),
        (4, 2.0, '小间距'),
        (8, 4.0, '基础间距'),
        (16, 8.0, '标准间距'),
        (24, 12.0, '中等间距'),
        (32, 16.0, '大间距'),
        (48, 24.0, '大组件间距'),
        (64, 32.0, '区块间距'),
        (100, 50.0, '大区块间距'),
        (200, 100.0, '页面边距'),
        (400, 200.0, '大组件宽度'),
        (600, 300.0, '内容区域'),
        (800, 400.0, '主要内容区'),
        (1000, 500.0, '大内容区'),
        (1200, 600.0, '全屏内容'),
        (1500, 750.0, '最大内容宽度'),
        (2000, 1000.0, '超大容器'),
    ]
    
    for px, dp, desc in common_sizes:
        reference.append(f'| {px}px | {dp}dp | {desc} |')
    
    reference.append('\n## 文字大小对照')
    reference.append('| 设计稿px | 适配sp | 用途说明 |')
    reference.append('|---------|--------|---------|')
    
    text_sizes = [
        (20, 10.0, '小字体'),
        (24, 12.0, '辅助文字'),
        (28, 14.0, '正文'),
        (32, 16.0, '标准正文'),
        (36, 18.0, '大正文'),
        (40, 20.0, '小标题'),
        (48, 24.0, '中标题'),
        (60, 30.0, '大标题'),
        (72, 36.0, '特大标题'),
        (96, 48.0, '展示标题'),
    ]
    
    for px, sp, desc in text_sizes:
        reference.append(f'| {px}px | {sp}sp | {desc} |')
    
    return '\n'.join(reference)

if __name__ == "__main__":
    print("生成平板横屏适配文件...")
    
    # 生成dimens.xml内容
    dimens_content = generate_tablet_dimens()
    with open("dimens_full.xml", "w", encoding="utf-8") as f:
        f.write(dimens_content)
    
    # 生成转换对照表
    reference_content = generate_conversion_reference()
    with open("tablet_adaptation_reference.md", "w", encoding="utf-8") as f:
        f.write(reference_content)
    
    print("文件生成完成:")
    print("- dimens_full.xml: 完整的适配尺寸文件")
    print("- tablet_adaptation_reference.md: 转换对照表")