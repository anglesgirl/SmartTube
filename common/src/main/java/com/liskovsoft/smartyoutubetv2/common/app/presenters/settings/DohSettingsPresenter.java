package com.liskovsoft.smartyoutubetv2.common.app.presenters.settings;

import android.content.Context;
import android.content.SharedPreferences;
import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.smartyoutubetv2.common.utils.SimpleEditDialog;

/** Edit the private DoH endpoint used by KatHttp3. Stored on-device only; restart to apply. */
public class DohSettingsPresenter {
    public static void show(Context context) {
        SharedPreferences prefs = context.getSharedPreferences("kathttp3", Context.MODE_PRIVATE);
        String current = prefs.getString("doh_endpoint", "");
        SimpleEditDialog.show(context, "DoH 端点（重启生效，填 default 清除）",
                "https://…/dns-query", current, newValue -> {
                    String value = newValue.trim();
                    if ("default".equalsIgnoreCase(value)) {
                        prefs.edit().remove("doh_endpoint").apply();
                        MessageHelpers.showLongMessage(context, "已清除自定义 DoH，重启 App 生效");
                        return true;
                    }
                    if (!value.startsWith("https://")) {
                        MessageHelpers.showLongMessage(context, "端点必须以 https:// 开头");
                        return false;
                    }
                    prefs.edit().putString("doh_endpoint", value).apply();
                    MessageHelpers.showLongMessage(context, "DoH 端点已保存，重启 App 生效");
                    return true;
                });
    }
}
