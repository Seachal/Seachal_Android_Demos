package com.seachal.seachaltest.filedownload

import android.content.Context
import android.os.Environment
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

/**
 * 文件下载管理器
 * 用于将 Assets 中的文件复制到外部存储
 * 
 * @author Seachal
 * @date 2024-12-19
 */
class FileDownloadManager(private val context: Context) {
    
    companion object {
        private const val TAG = "FileDownloadManager"
        private const val DOWNLOAD_FOLDER = "SeachalDownloads" // 下载文件夹名称
    }
    
    /**
     * 下载监听接口
     */
    interface DownloadListener {
        /**
         * 下载开始
         */
        fun onDownloadStart()
        
        /**
         * 下载进度更新
         * @param progress 进度 0-100
         */
        fun onDownloadProgress(progress: Int)
        
        /**
         * 下载成功
         * @param filePath 下载后的文件路径
         */
        fun onDownloadSuccess(filePath: String)
        
        /**
         * 下载失败
         * @param error 错误信息
         */
        fun onDownloadError(error: String)
    }
    
    /**
     * 从 Assets 复制文件到外部存储
     * 
     * @param assetFileName Assets 中的文件名
     * @param listener 下载监听器
     */
    suspend fun downloadFileFromAssets(
        assetFileName: String,
        listener: DownloadListener? = null
    ): String? = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "开始下载文件: $assetFileName")
            listener?.onDownloadStart()
            
            // 检查外部存储是否可用
            if (!isExternalStorageAvailable()) {
                val error = "外部存储不可用"
                Log.e(TAG, error)
                listener?.onDownloadError(error)
                return@withContext null
            }
            
            // 创建下载目录
            val downloadDir = getDownloadDirectory()
            if (!downloadDir.exists()) {
                if (!downloadDir.mkdirs()) {
                    val error = "无法创建下载目录: ${downloadDir.absolutePath}"
                    Log.e(TAG, error)
                    listener?.onDownloadError(error)
                    return@withContext null
                }
            }
            
            // 目标文件
            val targetFile = File(downloadDir, assetFileName)
            
            // 如果文件已存在，直接返回路径
            if (targetFile.exists()) {
                Log.d(TAG, "文件已存在: ${targetFile.absolutePath}")
                listener?.onDownloadProgress(100)
                listener?.onDownloadSuccess(targetFile.absolutePath)
                return@withContext targetFile.absolutePath
            }
            
            // 从 Assets 读取文件
            val inputStream: InputStream = context.assets.open(assetFileName)
            val fileSize = inputStream.available()
            Log.d(TAG, "文件大小: $fileSize bytes")
            
            // 写入到目标文件
            val outputStream = FileOutputStream(targetFile)
            val buffer = ByteArray(8192) // 8KB 缓冲区
            var bytesRead: Int
            var totalBytesRead = 0
            
            while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                outputStream.write(buffer, 0, bytesRead)
                totalBytesRead += bytesRead
                
                // 计算并更新进度
                if (fileSize > 0) {
                    val progress = (totalBytesRead * 100 / fileSize)
                    listener?.onDownloadProgress(progress)
                }
            }
            
            // 关闭流
            inputStream.close()
            outputStream.close()
            
            Log.d(TAG, "文件下载完成: ${targetFile.absolutePath}")
            listener?.onDownloadSuccess(targetFile.absolutePath)
            
            return@withContext targetFile.absolutePath
            
        } catch (e: Exception) {
            val error = "下载文件失败: ${e.message}"
            Log.e(TAG, error, e)
            listener?.onDownloadError(error)
            return@withContext null
        }
    }
    
    /**
     * 检查外部存储是否可用
     */
    private fun isExternalStorageAvailable(): Boolean {
        val state = Environment.getExternalStorageState()
        return Environment.MEDIA_MOUNTED == state
    }
    
    /**
     * 获取下载目录
     * 优先使用 Downloads 目录，如果不可用则使用应用外部存储目录
     */
    private fun getDownloadDirectory(): File {
        return try {
            // 尝试使用公共下载目录
            val publicDownloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            File(publicDownloadsDir, DOWNLOAD_FOLDER)
        } catch (e: Exception) {
            // 降级到应用外部存储目录
            Log.w(TAG, "无法访问公共下载目录，使用应用外部存储目录", e)
            File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), DOWNLOAD_FOLDER)
        }
    }
    
    /**
     * 检查文件是否已下载
     * 
     * @param fileName 文件名
     * @return 文件路径，如果不存在返回 null
     */
    fun getDownloadedFilePath(fileName: String): String? {
        val downloadDir = getDownloadDirectory()
        val file = File(downloadDir, fileName)
        return if (file.exists()) {
            file.absolutePath
        } else {
            null
        }
    }
    
    /**
     * 删除已下载的文件
     * 
     * @param fileName 文件名
     * @return 是否删除成功
     */
    fun deleteDownloadedFile(fileName: String): Boolean {
        return try {
            val downloadDir = getDownloadDirectory()
            val file = File(downloadDir, fileName)
            if (file.exists()) {
                val result = file.delete()
                Log.d(TAG, "删除文件 $fileName: $result")
                result
            } else {
                Log.d(TAG, "文件不存在: $fileName")
                true
            }
        } catch (e: Exception) {
            Log.e(TAG, "删除文件失败: ${e.message}", e)
            false
        }
    }
    
    /**
     * 获取下载目录路径
     */
    fun getDownloadDirectoryPath(): String {
        return getDownloadDirectory().absolutePath
    }
    
    /**
     * 清空下载目录
     */
    fun clearDownloadDirectory(): Boolean {
        return try {
            val downloadDir = getDownloadDirectory()
            if (downloadDir.exists()) {
                downloadDir.listFiles()?.forEach { file ->
                    file.delete()
                }
                Log.d(TAG, "下载目录已清空")
                true
            } else {
                Log.d(TAG, "下载目录不存在")
                true
            }
        } catch (e: Exception) {
            Log.e(TAG, "清空下载目录失败: ${e.message}", e)
            false
        }
    }
}





