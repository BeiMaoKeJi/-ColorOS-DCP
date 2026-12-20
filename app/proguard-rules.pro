# Demo 未开启混淆；如以后开启 minify，请保留 Shizuku UserService 与 AIDL Stub。
-keep class com.starshine.dpcdemo.DpcShellService { *; }
-keep class com.starshine.dpcdemo.IDpcShellService { *; }
-keep class com.starshine.dpcdemo.IDpcShellService$Stub { *; }