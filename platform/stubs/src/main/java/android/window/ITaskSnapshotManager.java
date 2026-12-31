package android.window;

import android.os.RemoteException;

public interface ITaskSnapshotManager {
    TaskSnapshot getTaskSnapshot(int taskId, long latestCaptureTime, int retrieveResolution) throws RemoteException;
}
