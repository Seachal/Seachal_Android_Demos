package com.zxxk.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import androidx.core.content.FileProvider
import com.hjq.toast.ToastUtils
import com.tencent.bugly.crashreport.CrashReport
import com.zxxk.base.ZxxkApplication
import java.io.File
import java.util.Locale

object FileUtil {

    /**
     * 返回指定路径文件的容量描述
     */
    fun getFormatFileSize(path: String): String {
        val file = File(path)

        if (file.exists()) {
            val fileSize = getFileSize(file)
            val formattedSize = formatFileSize(fileSize)

            println("文件大小: $formattedSize")
            return formattedSize
        } else {
            println("文件不存在")
            return "文件不存在"
        }
    }

    fun formatFileSize(size: Long): String {
        val kb = 1024.0
        val mb = kb * 1024
        val gb = mb * 1024

        return when {
            size < kb -> "$size B"
            size < mb -> String.format("%.2fK", size / kb)
            size < gb -> String.format("%.2fM", size / mb)
            else -> String.format("%.2fG", size / gb)
        }
    }

    fun getFileSize(file: File): Long {
        return file.length()
    }

    private val mineMapTable = arrayOf(
        arrayOf(".doc", "application/msword"),
        arrayOf(".docx", "application/msword"),
        arrayOf(".zip", "application/zip"),
        arrayOf(".pdf", "application/pdf"),
        arrayOf(".xls", "application/vnd.ms-excel"),
        arrayOf(".xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
        arrayOf (".ppt", "application/vnd.ms-powerpoint"),
        arrayOf (".pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation"),
        arrayOf("", "*/*")
    )

    fun getFileType(fileName: String): String {
        var type = "*/*"
        val dotIndex: Int = fileName.lastIndexOf(".")
        if (dotIndex < 0) {
            return type
        }
        val end: String = fileName.substring(dotIndex).lowercase(Locale.getDefault())
        for (strings in mineMapTable) {
            if (end == strings[0]) {
                type = strings[1]
            }
        }
        return type
    }

    fun readCrashLogContent(filePath: String): String {
        // 添加空值检查
        val application = ZxxkApplication.instance
        application.baseContext ?: return ""

        val path = ZxxkApplication.instance.baseContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)?.absolutePath
            ?.plus(File.separator + "xkw" + File.separator) ?: return ""

        val crashLogFile = File(path, filePath)

        if (!crashLogFile.exists() || !crashLogFile.isFile) {
            return ""
        }

        // 添加文件大小检查，防止内存溢出
        val maxFileSize = 10 * 1024 * 1024 // 10MB
        if (crashLogFile.length() > maxFileSize) {
            return ""
        }

        return try {
            crashLogFile.bufferedReader().use { reader ->
                reader.readText()
            }
        } catch (e: Exception) {
            CrashReport.postCatchedException(e)
            ""
        }
    }

    fun openAssignFolder13(context: Context, downloadFilePath: String) {
        val file = File(downloadFilePath)
        if (!file.exists()) {
            ToastUtil.showToast("文件不存在")
            return
        }

        try {
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileProvider",
                file
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, getFileType(file.name))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            // 查询可以处理此Intent的应用（使用新API）
            val activities = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.queryIntentActivities(
                    intent,
                    PackageManager.ResolveInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.queryIntentActivities(intent, 0)
            }



            if (activities.isNotEmpty()) {
                // 获取第一个可用的应用信息
                var resolveInfo = activities[0]
                var browserInfo = activities.find { it.activityInfo.packageName.contains("browser") }
                if(browserInfo !=null ){
                    resolveInfo = browserInfo
                }
                val preferredPackages = listOf(
                    "cn.wps.moffice_eng",  // WPS Office
                    "com.microsoft.office.word",  // Microsoft Word
                    "com.microsoft.office.powerpoint",  // Microsoft PowerPoint
                    "com.adobe.reader",  // Adobe Acrobat Reader
                    "com.kdan.reader",  // PDF Reader
                    "com.hihonor.filemanager",
                    // 添加其他您偏好的应用包名
                )
                // 尝试按优先级查找
                for (packageName in preferredPackages) {
                    val found = activities.find { it.activityInfo.packageName == packageName }
                    if (found != null) {
                        resolveInfo = found
                        break
                    }
                }
                // 创建一个新的Intent，指定特定的应用
                val specificIntent = Intent(Intent.ACTION_VIEW)
                specificIntent.setDataAndType(uri, getFileType(file.name))
                specificIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    specificIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }

                // 设置特定的应用包名和活动
                specificIntent.setClassName(
                    resolveInfo.activityInfo.packageName,
                    resolveInfo.activityInfo.name
                )

                try {
                    context.startActivity(specificIntent)
                } catch (e: Exception) {
//                    Toast.makeText(this, "打开文件失败: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            } else {
                ToastUtil.showToast("没有找到可以打开此文件的应用")
            }

//            // 检查是否有默认应用
//            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            e.printStackTrace()
        }
    }

    fun openAssignFolder(context: Context, downloadFilePath: String) {
        val file = File(downloadFilePath)
        if (!file.exists()) {
            ToastUtil.showToast("文件不存在")
            return
        }

        try {
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileProvider",
                file
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, getFileType(file.name))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            // 检查是否有默认应用
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
            } else {
                ToastUtils.show("未找到可打开此文件的应用～")
            }
        } catch (e: ActivityNotFoundException) {
            e.printStackTrace()
        }
    }

    fun isExactlyAndroid13(): Boolean {
        return Build.VERSION.SDK_INT == Build.VERSION_CODES.TIRAMISU // API 33
    }

    /**
     * 通用的文件打开分享方法
     * 使用系统选择器打开文件，支持多种应用
     * 
     * @param context 上下文对象
     * @param filePath 文件路径
     * @param chooserTitle 选择器标题，默认为"选择一个应用来打开文件"
     */
    fun openFileWithChooser(context: Context, filePath: String, chooserTitle: String = "选择一个应用来打开文件") {
        val file = File(filePath)
        if (!file.exists()) {
            ToastUtils.show("文件不存在～")
            return
        }
        
        try {
            // 创建打开文件的 Intent
            val intent = Intent(Intent.ACTION_VIEW)
            
            // 设置文件 Uri 和类型
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileProvider",
                file
            )
            intent.setDataAndType(uri, getFileType(file.name))
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            
            // 创建选择器
            val chooser = Intent.createChooser(intent, chooserTitle)
            
            // 验证系统是否有接收的应用
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(chooser)
            } else {
                ToastUtils.show("未找到可打开此文件的应用～")
            }
        } catch (e: Exception) {
            e.printStackTrace()
            ToastUtils.show("打开文件失败: ${e.message}")
        }
    }

}