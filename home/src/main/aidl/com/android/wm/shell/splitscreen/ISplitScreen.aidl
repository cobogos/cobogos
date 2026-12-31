package com.android.wm.shell.splitscreen;

import android.os.Bundle;

// Only the call Home makes, with the number of the platform:
// frameworks/base/libs/WindowManager/Shell/.../splitscreen/ISplitScreen.aidl
// The last two arguments have types of the platform. Home sends null, which is written the same for any type.
interface ISplitScreen {
    oneway void startTasks(int taskId1, in Bundle options1, int taskId2, in Bundle options2, int splitPosition, int snapPosition, in Bundle remoteTransition, in Bundle instanceId) = 10;
}
