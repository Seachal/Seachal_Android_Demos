package com.seachal.seachaltest.webview;

import android.Manifest;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.webkit.ConsoleMessage;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.seachal.seachaltest.R;

/**
 * WebView 相机持续预览功能演示 Activity
 * 
 * 功能说明：
 * 1. 实现类似原生相机应用的持续预览功能
 * 2. 用户可以在实时画面中选择拍摄内容
 * 3. 提供拍照辅助功能（网格线、焦点框等）
 * 4. 支持多种拍照模式和滤镜效果
 * 5. 优化的用户体验和流畅的操作
 * 
 * 技术要点：
 * - 使用 getUserMedia 实现持续视频流预览
 * - 通过 Canvas 实现实时图像处理和滤镜
 * - 提供专业的相机 UI 和交互体验
 * - 优化性能避免内存泄漏
 * 
 * @author Seachal
 * @since 2025-01-18
 */
public class WebViewCameraPreviewActivity extends AppCompatActivity {
    
    private static final String TAG = "WebViewCameraPreview";
    private static final int PERMISSION_REQUEST_CODE = 1002;
    
    // 需要申请的权限列表
    private static final String[] REQUIRED_PERMISSIONS = {
        Manifest.permission.CAMERA,
        Manifest.permission.RECORD_AUDIO,
        Manifest.permission.MODIFY_AUDIO_SETTINGS
    };
    
    private WebView webView;
    private PermissionRequest pendingPermissionRequest;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_webview_camera_preview);
        
        initViews();
        setupWebView();
        
        // 检查并申请权限
        if (checkPermissions()) {
            loadCameraPreviewPage();
        } else {
            requestPermissions();
        }
    }
    
    /**
     * 初始化视图
     */
    private void initViews() {
        webView = findViewById(R.id.webview_camera_preview);
    }
    
    /**
     * 配置 WebView 设置
     */
    private void setupWebView() {
        WebSettings settings = webView.getSettings();
        
        // 启用 JavaScript
        settings.setJavaScriptEnabled(true);
        
        // 启用 DOM 存储
        settings.setDomStorageEnabled(true);
        
        // 启用数据库存储
        settings.setDatabaseEnabled(true);
        
        // 启用 WebRTC 和媒体访问
        settings.setMediaPlaybackRequiresUserGesture(false);
        
        // 允许文件访问
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        
        // 混合内容模式
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            settings.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        }
        
        // 硬件加速支持
        settings.setRenderPriority(WebSettings.RenderPriority.HIGH);
        
        // 用户代理
        settings.setUserAgentString(settings.getUserAgentString() + " WebViewCameraPreview/1.0");
        
        // 设置 WebViewClient
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                Log.d(TAG, "相机预览页面加载完成: " + url);
            }
            
            @Override
            public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
                super.onReceivedError(view, errorCode, description, failingUrl);
                Log.e(TAG, "页面加载错误: " + description);
                showErrorDialog("页面加载失败", description);
            }
        });
        
        // 设置 WebChromeClient 处理权限和媒体相关功能
        webView.setWebChromeClient(new WebChromeClient() {
            
            @Override
            @RequiresApi(api = Build.VERSION_CODES.LOLLIPOP)
            public void onPermissionRequest(PermissionRequest request) {
                Log.d(TAG, "收到相机预览权限申请: " + java.util.Arrays.toString(request.getResources()));
                
                // 检查申请的权限类型
                String[] requestedResources = request.getResources();
                boolean needsCamera = false;
                boolean needsAudio = false;
                
                for (String resource : requestedResources) {
                    if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(resource)) {
                        needsCamera = true;
                    } else if (PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(resource)) {
                        needsAudio = true;
                    }
                }
                
                // 如果需要相机权限，先检查 Android 系统权限
                if (needsCamera || needsAudio) {
                    if (checkPermissions()) {
                        // 权限已授予，直接授权给 WebView
                        Log.d(TAG, "相机预览权限已存在，授权给 WebView");
                        request.grant(requestedResources);
                    } else {
                        // 保存请求，等待权限申请结果
                        Log.d(TAG, "需要申请相机预览权限，保存请求");
                        pendingPermissionRequest = request;
                        requestPermissions();
                    }
                } else {
                    // 其他权限直接授予
                    request.grant(requestedResources);
                }
            }
            
            @Override
            public void onPermissionRequestCanceled(PermissionRequest request) {
                super.onPermissionRequestCanceled(request);
                Log.d(TAG, "相机预览权限申请被取消");
                pendingPermissionRequest = null;
            }
            
            @Override
            public boolean onConsoleMessage(ConsoleMessage consoleMessage) {
                Log.d(TAG, "预览页面 Console: " + consoleMessage.message() + 
                     " -- From line " + consoleMessage.lineNumber() + 
                     " of " + consoleMessage.sourceId());
                return true;
            }
            
            @Override
            public boolean onShowFileChooser(WebView webView, ValueCallback<Uri[]> filePathCallback, 
                                           FileChooserParams fileChooserParams) {
                // 处理文件选择（如果需要）
                return super.onShowFileChooser(webView, filePathCallback, fileChooserParams);
            }
        });
    }
    
    /**
     * 检查是否已获得所有必需的权限
     */
    private boolean checkPermissions() {
        for (String permission : REQUIRED_PERMISSIONS) {
            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                Log.d(TAG, "相机预览权限未授予: " + permission);
                return false;
            }
        }
        Log.d(TAG, "所有相机预览权限已授予");
        return true;
    }
    
    /**
     * 申请权限
     */
    private void requestPermissions() {
        Log.d(TAG, "申请相机预览权限");
        
        // 检查是否需要显示权限说明
        boolean shouldShowRationale = false;
        for (String permission : REQUIRED_PERMISSIONS) {
            if (ActivityCompat.shouldShowRequestPermissionRationale(this, permission)) {
                shouldShowRationale = true;
                break;
            }
        }
        
        if (shouldShowRationale) {
            // 显示权限说明对话框
            new AlertDialog.Builder(this)
                .setTitle("相机预览权限申请")
                .setMessage("为了实现实时相机预览功能，需要授予相机和麦克风权限。这样您就可以在网页中看到实时的相机画面，选择要拍摄的内容。")
                .setPositiveButton("确定", (dialog, which) -> {
                    ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, PERMISSION_REQUEST_CODE);
                })
                .setNegativeButton("取消", (dialog, which) -> {
                    handlePermissionDenied();
                })
                .show();
        } else {
            // 直接申请权限
            ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, PERMISSION_REQUEST_CODE);
        }
    }
    
    /**
     * 处理权限申请结果
     */
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, 
                                         @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        
        if (requestCode == PERMISSION_REQUEST_CODE) {
            boolean allGranted = true;
            
            for (int result : grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) {
                    allGranted = false;
                    break;
                }
            }
            
            if (allGranted) {
                Log.d(TAG, "相机预览权限申请成功");
                Toast.makeText(this, "相机预览权限申请成功", Toast.LENGTH_SHORT).show();
                
                // 如果有待处理的 WebView 权限请求，现在授予它
                if (pendingPermissionRequest != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    Log.d(TAG, "授权待处理的相机预览权限请求");
                    pendingPermissionRequest.grant(pendingPermissionRequest.getResources());
                    pendingPermissionRequest = null;
                }
                
                // 加载相机预览页面
                loadCameraPreviewPage();
            } else {
                Log.d(TAG, "相机预览权限申请被拒绝");
                handlePermissionDenied();
            }
        }
    }
    
    /**
     * 处理权限被拒绝的情况
     */
    private void handlePermissionDenied() {
        Toast.makeText(this, "相机预览权限被拒绝，无法使用实时预览功能", Toast.LENGTH_LONG).show();
        
        // 取消待处理的权限请求
        if (pendingPermissionRequest != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            pendingPermissionRequest.deny();
            pendingPermissionRequest = null;
        }
        
        // 显示设置页面引导
        showPermissionSettingsDialog();
    }
    
    /**
     * 显示权限设置对话框
     */
    private void showPermissionSettingsDialog() {
        new AlertDialog.Builder(this)
            .setTitle("相机预览权限被拒绝")
            .setMessage("实时相机预览功能需要相机和麦克风权限，请到设置中手动开启，以获得最佳的拍照体验。")
            .setPositiveButton("去设置", (dialog, which) -> {
                Toast.makeText(this, "请在应用设置中开启相机和麦克风权限", Toast.LENGTH_LONG).show();
            })
            .setNegativeButton("取消", null)
            .show();
    }
    
    /**
     * 加载相机预览页面
     */
    private void loadCameraPreviewPage() {
        Log.d(TAG, "加载相机预览页面");
        webView.loadUrl("file:///android_asset/camera_preview.html");
    }
    
    /**
     * 显示错误对话框
     */
    private void showErrorDialog(String title, String message) {
        new AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("确定", null)
            .show();
    }
    
    @Override
    public void onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (webView != null) {
            webView.destroy();
        }
    }
}
