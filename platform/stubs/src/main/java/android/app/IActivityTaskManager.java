package android.app;

import android.os.Bundle;
import android.os.RemoteException;
import android.window.ITaskSnapshotManager;

public interface IActivityTaskManager {
    int startActivityFromRecents(int taskId, Bundle options) throws RemoteException;

    boolean removeTask(int taskId) throws RemoteException;

    void removeAllVisibleRecentTasks() throws RemoteException;

    ITaskSnapshotManager getTaskSnapshotManager() throws RemoteException;
}
