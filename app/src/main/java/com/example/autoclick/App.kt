package com.example.autoclick

import android.app.Application
import com.example.autoclick.shizuku.ShizukuManager

/**
 *  @ProjectName:   AutoClick
 *      @Package:   com.example.autoclick
 *    @ClassName:   App
 *  @Description:   kotlin类作用描述
 *       @Author:   毛毛虫
 *   @CreateDate:   2026/12/11
 *   @UpdateUser:   更新者
 *   @UpdateDate:   18:16
 * @UpdateRemark:   更新说明
 *      @Version:   1.0
 */
class App : Application(){
    override fun onCreate() {
        super.onCreate()
        ShizukuManager.instance.init()
    }
}