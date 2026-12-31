package android.window;

import android.os.Binder;
import android.os.RemoteException;

public interface ITaskSnapshotListener {
    void onTaskSnapshotChanged(int taskId, TaskSnapshot taskSnapshot) throws RemoteException;

    void onTaskSnapshotReleased(int taskId) throws RemoteException;

    abstract class Stub extends Binder implements ITaskSnapshotListener {
    }
}
