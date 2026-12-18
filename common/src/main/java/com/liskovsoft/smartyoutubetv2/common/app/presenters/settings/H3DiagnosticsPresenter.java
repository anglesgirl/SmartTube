package com.liskovsoft.smartyoutubetv2.common.app.presenters.settings;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.LinkProperties;
import android.net.Network;
import android.os.Build;

import com.liskovsoft.sharedutils.http3.KatHttp3Diagnostics;
import com.liskovsoft.smartyoutubetv2.common.prefs.NetworkData;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerTweaksData;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.UiOptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.base.BasePresenter;

import java.util.List;

public class H3DiagnosticsPresenter extends BasePresenter<Void> {
    public H3DiagnosticsPresenter(Context context) {
        super(context);
    }

    public static H3DiagnosticsPresenter instance(Context context) {
        return new H3DiagnosticsPresenter(context);
    }

    public void show() {
        AppDialogPresenter dialog = AppDialogPresenter.instance(getContext());
        List<String> h3Events = KatHttp3Diagnostics.snapshot();
        PlayerTweaksData tweaks = PlayerTweaksData.instance(getContext());
        long callFactoryEntries = KatHttp3Diagnostics.browseCallFactoryEntryCount();

        StringBuilder report = new StringBuilder();
        report.append("Build: ").append(getBuildIdentity()).append("\n")
                .append("Diagnostic process session: ").append(KatHttp3Diagnostics.processSessionId())
                .append(" (changes after app process restart)\n")
                .append("Shared OkHttp APIs/services, Glide URL images, and ExoPlayer HTTP media: strict KatHttp3 HTTP/3; no Cronet or TCP fallback\n")
                .append("Separate platform paths: Android WebView browsing/sign-in/PoToken pages; standalone appupdatechecker2 DownloadListener uses URLConnection/Android DownloadManager\n")
                .append("Android 8 以下：明确报告 API 版本不支持 KatHttp3\n")
                .append("DNS: A/AAAA/HTTPS(ECH) records use Cloudflare Gateway DoH over platform HTTPS; its endpoint hostname uses system DNS (DoH is outside H3)\n")
                .append("非 H3 路径的 App 首选 DNS: ").append(getPreferredDnsDescription(tweaks)).append("\n")
                .append("视频播放网络引擎: KatHttp3 (HTTP/3 only)\n")
                .append("Conscrypt: ").append(NetworkData.instance(getContext()).isConscryptEnabled() ? "已启用（Java TLS Provider）" : "未启用").append("\n")
                .append("系统 Private DNS / DoT: ").append(getPrivateDnsStatus()).append("\n")
                .append("Browse POST Call.Factory 入口累计（本进程）：").append(callFactoryEntries).append("\n")
                .append("诊断阶段：BrowsePresenter focus/load/subscribe → Home Observable → BrowseService2 before Retrofit → Call.Factory → H3 outcome\n")
                .append(KatHttp3Diagnostics.lastResolvedSummary()).append("\n")
                .append("请求参数、Cookie、认证信息和请求正文不会显示\n\n")
                .append("最近 Browse 加载阶段 / 传输：\n");

        if (callFactoryEntries == 0) {
            report.append("当前诊断进程尚未记录 Browse POST 进入 Retrofit Call.Factory。\n");
        }
        if (h3Events.isEmpty()) {
            report.append("当前诊断进程尚未记录 Browse 加载或传输阶段。\n");
        } else {
            for (String event : h3Events) {
                report.append(event).append("\n\n");
            }
        }

        dialog.appendLongTextCategory("最近的网络请求", UiOptionItem.from(report.toString()));
        dialog.showDialog("H3 / DNS 诊断（测试）");
    }

    private String getBuildIdentity() {
        try {
            PackageManager packageManager = getContext().getPackageManager();
            PackageInfo packageInfo = packageManager.getPackageInfo(getContext().getPackageName(), 0);
            long versionCode = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
                    ? packageInfo.getLongVersionCode()
                    : packageInfo.versionCode;
            CharSequence label = packageManager.getApplicationLabel(getContext().getApplicationInfo());
            boolean debuggable = (getContext().getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
            return label + " / " + getContext().getPackageName() + " / " + packageInfo.versionName +
                    " (" + versionCode + ") / " + (debuggable ? "debuggable" : "not debuggable");
        } catch (PackageManager.NameNotFoundException e) {
            return getContext().getPackageName() + " / package metadata unavailable";
        }
    }

    private String getPreferredDnsDescription(PlayerTweaksData tweaks) {
        switch (tweaks.getPreferredDnsType()) {
            case PlayerTweaksData.DNS_TYPE_IPV4:
                return "IPv4 DNS（OkHttp 使用系统解析并优先 IPv4；仍走系统 Private DNS）";
            case PlayerTweaksData.DNS_TYPE_GOOGLE:
                return "Google DNS（OkHttp 直接使用 Google 公共 DNS；不走系统 Private DNS）";
            case PlayerTweaksData.DNS_TYPE_SYSTEM:
            default:
                return "默认（OkHttp 使用 Android 系统解析）";
        }
    }

    private String getPrivateDnsStatus() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return "此 Android 版本不提供活动状态（需要 Android 9+）";
        }

        try {
            ConnectivityManager manager = (ConnectivityManager) getContext()
                    .getSystemService(Context.CONNECTIVITY_SERVICE);
            if (manager == null) {
                return "无法读取网络状态";
            }

            Network network = manager.getActiveNetwork();
            if (network == null) {
                return "没有活动网络";
            }

            LinkProperties properties = manager.getLinkProperties(network);
            if (properties == null) {
                return "无法读取活动网络属性";
            }

            if (!properties.isPrivateDnsActive()) {
                return "当前网络未激活";
            }

            String serverName = properties.getPrivateDnsServerName();
            return serverName == null || serverName.isEmpty()
                    ? "活动（系统自动选择服务器）"
                    : "活动（" + serverName + "）";
        } catch (SecurityException e) {
            return "无权读取网络状态";
        }
    }
}
