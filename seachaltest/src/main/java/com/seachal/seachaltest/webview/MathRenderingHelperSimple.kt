package com.seachal.seachaltest.webview

import android.content.Context
import android.os.Build
import android.util.Log
import android.webkit.WebView

/**
 * 简化版数学公式渲染辅助工具类
 * 
 * 不依赖 androidx.webkit 库，使用原生 WebView API 实现
 * 专门为解决 Android 10-13 系统上 WebView 数学公式渲染问题而设计。
 * 
 * @author Seachal  
 * @since 2025-01-27
 * @version 1.1 - 简化版，无外部依赖
 */
object MathRenderingHelperSimple {
    
    private const val TAG = "MathRenderingSimple"
    
    // WebView 版本阈值
    private const val CHROME_VERSION_THRESHOLD = 100
    
    // MathJax CDN 地址
    private const val MATHJAX_CDN_PRIMARY = "https://cdn.jsdelivr.net/npm/mathjax@3/es5/tex-svg.js"
    private const val MATHJAX_CDN_BACKUP = "https://cdn.jsdelivr.net/npm/mathjax@3/es5/tex-mml-chtml.js"
    
    /**
     * WebView 版本信息
     */
    data class WebViewVersionInfo(
        val versionName: String,
        val majorVersion: Int,
        val isChromeBased: Boolean,
        val needsMathJaxEnhancement: Boolean,
        val supportLevel: SupportLevel
    )
    
    /**
     * 数学公式支持级别
     */
    enum class SupportLevel {
        EXCELLENT,   // 完美支持，无需增强
        GOOD,        // 良好支持，轻微增强
        POOR,        // 支持较差，需要增强
        CRITICAL     // 严重问题，必须增强
    }
    
    /**
     * 获取 WebView 版本信息
     */
    fun getWebViewVersionInfo(context: Context): WebViewVersionInfo {
        return try {
            val webViewPackageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WebView.getCurrentWebViewPackage()
            } else {
                null
            }
            
            val versionName = webViewPackageInfo?.versionName ?: "Unknown"
            val majorVersion = extractMajorVersion(versionName)
            val isChromeBased = versionName.contains("Chrome", ignoreCase = true) || 
                               versionName.contains("WebView", ignoreCase = true)
            
            val supportLevel = determineSupportLevel(majorVersion)
            val needsEnhancement = needsMathJaxEnhancement(majorVersion, supportLevel)
            
            Log.i(TAG, "WebView Version Analysis:")
            Log.i(TAG, "  Version Name: $versionName")
            Log.i(TAG, "  Major Version: $majorVersion")
            Log.i(TAG, "  Chrome-based: $isChromeBased")
            Log.i(TAG, "  Support Level: $supportLevel")
            Log.i(TAG, "  Needs Enhancement: $needsEnhancement")
            Log.i(TAG, "  Android API: ${Build.VERSION.SDK_INT}")
            
            WebViewVersionInfo(
                versionName = versionName,
                majorVersion = majorVersion,
                isChromeBased = isChromeBased,
                needsMathJaxEnhancement = needsEnhancement,
                supportLevel = supportLevel
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error getting WebView version info", e)
            // 返回保守的默认值
            WebViewVersionInfo(
                versionName = "Unknown",
                majorVersion = 0,
                isChromeBased = false,
                needsMathJaxEnhancement = true,
                supportLevel = SupportLevel.CRITICAL
            )
        }
    }
    
    /**
     * 提取主版本号
     */
    private fun extractMajorVersion(versionName: String): Int {
        return try {
            val parts = versionName.split(".")
            if (parts.isNotEmpty()) {
                // 尝试提取数字部分
                val majorPart = parts[0].replace(Regex("[^0-9]"), "")
                if (majorPart.isNotEmpty()) {
                    majorPart.toInt()
                } else {
                    0
                }
            } else {
                0
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to extract major version from: $versionName", e)
            0
        }
    }
    
    /**
     * 确定支持级别
     */
    private fun determineSupportLevel(majorVersion: Int): SupportLevel {
        return when {
            majorVersion >= 110 -> SupportLevel.EXCELLENT  // Chrome 110+
            majorVersion >= 100 -> SupportLevel.GOOD       // Chrome 100-109
            majorVersion >= 80 -> SupportLevel.POOR        // Chrome 80-99
            majorVersion > 0 -> SupportLevel.CRITICAL      // Chrome <80
            else -> SupportLevel.CRITICAL                  // 未知版本
        }
    }
    
    /**
     * 判断是否需要 MathJax 增强
     */
    private fun needsMathJaxEnhancement(majorVersion: Int, supportLevel: SupportLevel): Boolean {
        // Android 版本检查
        val androidNeedsEnhancement = Build.VERSION.SDK_INT in Build.VERSION_CODES.Q..Build.VERSION_CODES.TIRAMISU
        
        // WebView 版本检查
        val webViewNeedsEnhancement = majorVersion < CHROME_VERSION_THRESHOLD || 
                                     supportLevel in listOf(SupportLevel.POOR, SupportLevel.CRITICAL)
        
        return androidNeedsEnhancement || webViewNeedsEnhancement
    }
    
    /**
     * 生成 MathJax 配置脚本
     */
    fun generateMathJaxConfig(): String {
        return """
            window.MathJax = {
                tex: {
                    inlineMath: [['$', '$'], ['\\(', '\\)']],
                    displayMath: [['$$', '$$'], ['\\[', '\\]']],
                    processEscapes: true,
                    processEnvironments: true,
                    tags: 'ams'
                },
                options: {
                    ignoreHtmlClass: 'tex2jax_ignore',
                    processHtmlClass: 'tex2jax_process'
                },
                svg: {
                    fontCache: 'local',
                    scale: 1.0,
                    minScale: 0.5,
                    mtextInheritFont: false,
                    merrorInheritFont: true,
                    mathmlSpacing: false,
                    skipAttributes: {},
                    exFactor: 0.5,
                    displayAlign: 'center',
                    displayIndent: '0'
                },
                loader: {
                    load: ['[tex]/ams', '[tex]/color', '[tex]/html']
                },
                startup: {
                    ready: function () {
                        console.log('MathJax is loaded, but not yet initialized');
                        MathJax.startup.defaultReady();
                        console.log('MathJax is initialized, and the initial typeset is queued');
                        
                        // 添加错误处理
                        MathJax.startup.promise.catch(function(err) {
                            console.error('MathJax startup error:', err);
                        });
                    }
                }
            };
        """
    }
    
    /**
     * 生成 MathJax 注入脚本
     */
    fun generateMathJaxInjectionScript(): String {
        return """
            (function() {
                // 检查是否已经加载
                if (window.MathJax && window.MathJax.version) {
                    console.log('MathJax already loaded, version:', window.MathJax.version);
                    return 'already_loaded';
                }
                
                // 检查是否正在加载
                if (window.mathJaxLoading) {
                    console.log('MathJax is already loading...');
                    return 'loading';
                }
                
                window.mathJaxLoading = true;
                
                // 配置 MathJax
                ${generateMathJaxConfig()}
                
                // 创建加载函数
                function loadMathJax(src, fallback) {
                    return new Promise(function(resolve, reject) {
                        var script = document.createElement('script');
                        script.type = 'text/javascript';
                        script.async = true;
                        script.src = src;
                        
                        script.onload = function() {
                            console.log('MathJax loaded from:', src);
                            window.mathJaxLoading = false;
                            resolve(src);
                        };
                        
                        script.onerror = function() {
                            console.warn('Failed to load MathJax from:', src);
                            if (fallback) {
                                loadMathJax(fallback).then(resolve).catch(reject);
                            } else {
                                window.mathJaxLoading = false;
                                reject(new Error('Failed to load MathJax'));
                            }
                        };
                        
                        // 超时处理
                        setTimeout(function() {
                            if (window.mathJaxLoading) {
                                console.warn('MathJax loading timeout for:', src);
                                script.onerror();
                            }
                        }, 10000); // 10秒超时
                        
                        document.head.appendChild(script);
                    });
                }
                
                // 开始加载
                loadMathJax('$MATHJAX_CDN_PRIMARY', '$MATHJAX_CDN_BACKUP')
                    .then(function(src) {
                        console.log('MathJax successfully loaded from:', src);
                        
                        // 等待初始化完成后重新渲染
                        if (window.MathJax && window.MathJax.startup) {
                            window.MathJax.startup.promise.then(function() {
                                console.log('MathJax initialization completed');
                                if (window.MathJax.typesetPromise) {
                                    return window.MathJax.typesetPromise();
                                }
                            }).then(function() {
                                console.log('Initial math typeset completed');
                            }).catch(function(err) {
                                console.error('MathJax initialization or typeset failed:', err);
                            });
                        }
                    })
                    .catch(function(err) {
                        console.error('Failed to load MathJax from all sources:', err);
                        window.mathJaxLoading = false;
                    });
                
                return 'loading_started';
            })();
        """
    }
    
    /**
     * 生成数学公式检测脚本
     */
    fun generateMathDetectionScript(): String {
        return """
            (function() {
                var mathElements = document.querySelectorAll('math, [latex], .math, .formula');
                var latexPattern = /\$\$[\s\S]*?\$\$|\$[^$]*\$|\\[[\s\S]*?\\]|\\([\s\S]*?\\)/g;
                var bodyText = document.body ? document.body.innerText : '';
                var hasLatexInText = latexPattern.test(bodyText);
                
                var result = {
                    mathElements: mathElements.length,
                    hasLatexText: hasLatexInText,
                    hasMathML: document.querySelector('math') !== null,
                    hasLatexAttribute: document.querySelector('[latex]') !== null,
                    totalMathContent: mathElements.length + (hasLatexInText ? 1 : 0)
                };
                
                console.log('Math detection result:', result);
                return JSON.stringify(result);
            })();
        """
    }
    
    /**
     * 生成数学公式重新渲染脚本
     */
    fun generateMathRetypesetScript(): String {
        return """
            (function() {
                if (!window.MathJax) {
                    return 'mathjax_not_loaded';
                }
                
                if (!window.MathJax.typesetPromise) {
                    return 'typeset_method_not_available';
                }
                
                console.log('Starting math retypeset...');
                
                try {
                    window.MathJax.typesetPromise().then(function() {
                        console.log('Math retypeset completed successfully');
                    }).catch(function(err) {
                        console.error('Math retypeset failed:', err);
                    });
                    
                    return 'retypeset_started';
                } catch (err) {
                    console.error('Error starting math retypeset:', err);
                    return 'retypeset_error: ' + err.message;
                }
            })();
        """
    }
    
    /**
     * 获取推荐的 WebView 设置
     */
    fun getRecommendedWebViewSettings(versionInfo: WebViewVersionInfo): Map<String, Any> {
        val settings = mutableMapOf<String, Any>()
        
        // 基础设置
        settings["javaScriptEnabled"] = true
        settings["domStorageEnabled"] = true
        settings["databaseEnabled"] = true
        settings["setSupportZoom"] = true
        settings["builtInZoomControls"] = true
        settings["displayZoomControls"] = false
        settings["useWideViewPort"] = true
        settings["loadWithOverviewMode"] = true
        settings["textZoom"] = 100
        
        // 根据版本调整设置
        when (versionInfo.supportLevel) {
            SupportLevel.EXCELLENT -> {
                settings["hardwareAccelerated"] = true
                settings["mixedContentMode"] = "MIXED_CONTENT_COMPATIBILITY_MODE"
            }
            SupportLevel.GOOD -> {
                settings["hardwareAccelerated"] = true
                settings["mixedContentMode"] = "MIXED_CONTENT_COMPATIBILITY_MODE"
            }
            SupportLevel.POOR -> {
                settings["hardwareAccelerated"] = false // 关闭硬件加速可能更稳定
                settings["mixedContentMode"] = "MIXED_CONTENT_NEVER_ALLOW"
            }
            SupportLevel.CRITICAL -> {
                settings["hardwareAccelerated"] = false
                settings["mixedContentMode"] = "MIXED_CONTENT_NEVER_ALLOW"
                settings["textZoom"] = 110 // 稍微放大以提高可读性
            }
        }
        
        return settings
    }
    
    /**
     * 获取诊断信息
     */
    fun getDiagnosticInfo(context: Context): String {
        val versionInfo = getWebViewVersionInfo(context)
        val settings = getRecommendedWebViewSettings(versionInfo)
        
        return buildString {
            appendLine("=== WebView 数学公式渲染诊断报告 ===")
            appendLine()
            appendLine("【系统信息】")
            appendLine("Android版本: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("设备型号: ${Build.MODEL}")
            appendLine("设备制造商: ${Build.MANUFACTURER}")
            appendLine()
            appendLine("【WebView信息】")
            appendLine("版本名称: ${versionInfo.versionName}")
            appendLine("主版本号: ${versionInfo.majorVersion}")
            appendLine("基于Chrome: ${versionInfo.isChromeBased}")
            appendLine("支持级别: ${versionInfo.supportLevel}")
            appendLine("需要增强: ${versionInfo.needsMathJaxEnhancement}")
            appendLine()
            appendLine("【推荐设置】")
            settings.forEach { (setting, value) ->
                appendLine("$setting: $value")
            }
            appendLine()
            appendLine("【建议】")
            when (versionInfo.supportLevel) {
                SupportLevel.EXCELLENT -> appendLine("• WebView版本很好，数学公式应该正常显示")
                SupportLevel.GOOD -> appendLine("• WebView版本较好，偶尔可能需要刷新")
                SupportLevel.POOR -> {
                    appendLine("• WebView版本较老，建议启用MathJax增强")
                    appendLine("• 考虑提示用户更新系统或浏览器")
                }
                SupportLevel.CRITICAL -> {
                    appendLine("• WebView版本过老，强烈建议启用MathJax增强")
                    appendLine("• 建议实现降级方案或提示用户升级系统")
                }
            }
        }
    }
}
