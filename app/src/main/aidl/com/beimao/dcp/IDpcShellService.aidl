package com.beimao.dcp;

import android.content.ComponentName;

/**
 * 运行在 Shizuku UserService（shell / root 身份）中的特权接口。
 */
interface IDpcShellService {

    /**
     * Shizuku 服务端约定的销毁事务号：
     * AIDL 中写 16777114（实际调用时为 16777115），实现里应结束进程。
     */
    void destroy() = 16777114;

    /**
     * 以 shell 身份通过系统 device_policy Binder 将 component 设为设备所有者。
     *
     * @param component 设备管理员接收器组件（包名/类名）
     * @param userId    目标用户，主用户为 0
     * @return null 表示成功；非 null 为错误信息
     */
    String setDeviceOwner(in ComponentName component, int userId) = 1;
}