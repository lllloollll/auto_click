package com.example.autoclick.floating

/**
 *  @ProjectName:   AutoClick
 *      @Package:   com.example.autoclick.floating
 *    @ClassName:   FloatingSavedStateOwner
 *  @Description:   kotlin类作用描述
 *       @Author:   毛毛虫
 *   @CreateDate:   2026/12/14
 *   @UpdateUser:   更新者
 *   @UpdateDate:   18:00
 * @UpdateRemark:   更新说明
 *      @Version:   1.0
 */

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner

class FloatingSavedStateOwner : SavedStateRegistryOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val controller =
        SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val savedStateRegistry: SavedStateRegistry
        get() = controller.savedStateRegistry

    init {
        // 必须在 Service 的 Lifecycle 进入 CREATED 后初始化
        controller.performAttach()
        controller.performRestore(null)

        lifecycleRegistry.currentState = Lifecycle.State.CREATED
    }

    fun destroy() {
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
    }
}