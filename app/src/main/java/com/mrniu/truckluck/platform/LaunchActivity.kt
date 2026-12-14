// Copyright The TruckLuck Contributors

package com.mrniu.truckluck.platform

import android.os.Bundle
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import com.pico.spatial.ui.platform.stub.SpatialLaunchActivity

/**
 * 入口 Activity。
 *
 * 系统返回交给场景决定是回到标题还是退出。手柄 B/Y 在控制器回调中直接读取。
 */
class LaunchActivity : SpatialLaunchActivity() {

    private val backCallback = OnBackInvokedCallback { if (!BackDispatch.dispatch()) finish() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        onBackInvokedDispatcher.registerOnBackInvokedCallback(
            OnBackInvokedDispatcher.PRIORITY_DEFAULT,
            backCallback,
        )
    }

    override fun onDestroy() {
        onBackInvokedDispatcher.unregisterOnBackInvokedCallback(backCallback)
        super.onDestroy()
    }
}
