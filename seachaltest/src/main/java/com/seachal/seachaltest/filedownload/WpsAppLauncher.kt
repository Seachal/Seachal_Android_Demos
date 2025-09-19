package com.seachal.seachaltest.filedownload

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import java.io.File

/**
 * WPS 应用启动器
 * 用于调用 WPS 应用打开压缩文件
 * 
 * @author Seachal
 * @date 2024-12-19
 */
class WpsAppLauncher(private val context: Context) {
    
    companion object {
        private const val TAG = "WpsAppLauncher"
        
        // WPS 相关包名列表
        private val WPS_PACKAGE_NAMES = listOf(
            "cn.wps.moffice_eng",     // WPS Office 国际版
            "cn.wps.moffice",         // WPS Office 国内版
            "com.kingsoft.writer",    // 金山文字
            "com.kingsoft.presentation", // 金山演示
            "com.kingsoft.spreadsheets"  // 金山表格
        )
        
        // 支持的压缩文件类型
        private val SUPPORTED_MIME_TYPES = mapOf(
            "zip" to "application/zip",
            "rar" to "application/vnd.rar",
            "7z" to "application/x-7z-compressed",
            "tar" to "application/x-tar",
            "gz" to "application/gzip"
        )
    }
    
    /**
     * WPS 应用信息
     */
    data class WpsAppInfo(
        val packageName: String,
        val appName: String,
        val isInstalled: Boolean
    )
    
    /**
     * 检查 WPS 应用安装情况
     * 
     * @return WPS 应用信息列表
     */
    fun checkWpsAppsInstallation(): List<WpsAppInfo> {
        val packageManager = context.packageManager
        return WPS_PACKAGE_NAMES.map { packageName ->
            val isInstalled = try {
                packageManager.getPackageInfo(packageName, 0)
                true
            } catch (e: PackageManager.NameNotFoundException) {
                false
            }
            
            val appName = if (isInstalled) {
                try {
                    val appInfo = packageManager.getApplicationInfo(packageName, 0)
                    packageManager.getApplicationLabel(appInfo).toString()
                } catch (e: Exception) {
                    packageName
                }
            } else {
                packageName
            }
            
            WpsAppInfo(packageName, appName, isInstalled)
        }
    }
    
    /**
     * 获取第一个已安装的 WPS 应用包名
     * 
     * @return WPS 包名，如果没有安装返回 null
     */
    fun getInstalledWpsPackage(): String? {
        return checkWpsAppsInstallation()
            .firstOrNull { it.isInstalled }
            ?.packageName
    }
    
    /**
     * 使用 WPS 打开文件
     * 
     * @param filePath 文件路径
     * @param preferredPackage 首选的 WPS 包名，为空则自动选择
     * @return 是否成功启动
     */
    fun openFileWithWps(filePath: String, preferredPackage: String? = null): Boolean {
        return try {
            val file = File(filePath)
            if (!file.exists()) {
                Log.e(TAG, "文件不存在: $filePath")
                return false
            }
            
            // 确定要使用的 WPS 包名
            val targetPackage = preferredPackage?.takeIf { isAppInstalled(it) } 
                ?: getInstalledWpsPackage()
            
            if (targetPackage == null) {
                Log.e(TAG, "没有找到已安装的 WPS 应用")
                return false
            }
            
            // 获取文件 MIME 类型
            val mimeType = getMimeType(file)
            
            // 创建 URI
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            
            // 创建 Intent
            val intent = Intent().apply {
                action = Intent.ACTION_VIEW
                setDataAndType(uri, mimeType)
                setPackage(targetPackage)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            
            Log.d(TAG, "使用 WPS 打开文件: $filePath")
            Log.d(TAG, "WPS 包名: $targetPackage")
            Log.d(TAG, "MIME 类型: $mimeType")
            
            context.startActivity(intent)
            return true
            
        } catch (e: Exception) {
            Log.e(TAG, "打开文件失败: ${e.message}", e)
            return false
        }
    }
    
    /**
     * 使用系统默认应用打开压缩文件（备用方案）
     * 
     * @param filePath 文件路径
     * @return 是否成功启动
     */
    fun openFileWithSystemDefault(filePath: String): Boolean {
        return try {
            val file = File(filePath)
            if (!file.exists()) {
                Log.e(TAG, "文件不存在: $filePath")
                return false
            }
            
            val mimeType = getMimeType(file)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            
            val intent = Intent().apply {
                action = Intent.ACTION_VIEW
                setDataAndType(uri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            
            // 检查是否有应用可以处理该文件类型
            val resolveInfos = context.packageManager.queryIntentActivities(intent, 0)
            if (resolveInfos.isEmpty()) {
                Log.e(TAG, "没有应用可以打开此文件类型: $mimeType")
                return false
            }
            
            Log.d(TAG, "使用系统默认应用打开文件: $filePath")
            Log.d(TAG, "可用应用数量: ${resolveInfos.size}")
            
            context.startActivity(intent)
            return true
            
        } catch (e: Exception) {
            Log.e(TAG, "使用系统默认应用打开文件失败: ${e.message}", e)
            return false
        }
    }
    
    /**
     * 显示应用选择器打开文件
     * 
     * @param filePath 文件路径
     * @param title 选择器标题
     * @return 是否成功启动
     */
    fun openFileWithChooser(filePath: String, title: String = "选择应用打开文件"): Boolean {
        return try {
            val file = File(filePath)
            if (!file.exists()) {
                Log.e(TAG, "文件不存在: $filePath")
                return false
            }
            
            val mimeType = getMimeType(file)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            
            val viewIntent = Intent().apply {
                action = Intent.ACTION_VIEW
                setDataAndType(uri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            
            val chooserIntent = Intent.createChooser(viewIntent, title).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            
            Log.d(TAG, "显示应用选择器打开文件: $filePath")
            
            context.startActivity(chooserIntent)
            return true
            
        } catch (e: Exception) {
            Log.e(TAG, "显示应用选择器失败: ${e.message}", e)
            return false
        }
    }
    
    /**
     * 检查应用是否已安装
     * 
     * @param packageName 包名
     * @return 是否已安装
     */
    private fun isAppInstalled(packageName: String): Boolean {
        return try {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        } catch (e: PackageManager.NameNotFoundException) {
            false
        }
    }
    
    /**
     * 根据文件扩展名获取 MIME 类型
     * 
     * @param file 文件
     * @return MIME 类型
     */
    private fun getMimeType(file: File): String {
        val fileName = file.name
        val dotIndex = fileName.lastIndexOf('.')
        val extension = if (dotIndex >= 0) {
            fileName.substring(dotIndex + 1).toLowerCase()
        } else {
            ""
        }
        return SUPPORTED_MIME_TYPES[extension] ?: "application/octet-stream"
    }
    
    /**
     * 获取支持的文件类型列表
     */
    fun getSupportedFileTypes(): List<String> {
        return SUPPORTED_MIME_TYPES.keys.toList()
    }
    
    /**
     * 检查文件类型是否被支持
     * 
     * @param fileName 文件名
     * @return 是否支持
     */
    fun isFileTypeSupported(fileName: String): Boolean {
        val extension = File(fileName).extension.toLowerCase()
        return SUPPORTED_MIME_TYPES.containsKey(extension)
    }
}


