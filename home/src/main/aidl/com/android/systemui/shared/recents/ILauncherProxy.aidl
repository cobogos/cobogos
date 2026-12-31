package com.android.systemui.shared.recents;

import android.os.Bundle;

// What SystemUI tells the launcher. Only the calls Home answers, with the numbers of the platform:
// frameworks/base/packages/SystemUI/shared/src/com/android/systemui/shared/recents/ILauncherProxy.aidl
oneway interface ILauncherProxy {
    void onOverviewToggle() = 6;
    void onOverviewShown(boolean triggeredFromAltTab) = 7;
    void onOverviewHidden(boolean triggeredFromAltTab, boolean triggeredFromHomeKey) = 8;
    void onInitialize(in Bundle params) = 12;
}
