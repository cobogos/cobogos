package android.content.om;

import android.os.IBinder;
import android.os.RemoteException;

public interface IOverlayManager {
    boolean setEnabled(String packageName, boolean enable, int userId) throws RemoteException;

    abstract class Stub {
        public static IOverlayManager asInterface(IBinder binder) {
            throw new UnsupportedOperationException("a stub");
        }
    }
}
