# Platform

`stubs/` declares the few platform classes that Home uses in the system image and the public SDK does not have. The app compiles against them and does not carry them. They are written from the signatures in the LineageOS 24 tree (Android 17), and have to be compared with it again at each new Android version.

| Stub | What Home needs it for |
|---|---|
| `ActivityTaskManager`, `IActivityTaskManager` | Opening and closing a recent app |
| `ITaskSnapshotManager`, `ITaskSnapshotListener`, `TaskSnapshot` | The picture on a card of Multitasking |
| `IOverlayManager`, `ServiceManager` | Making the whole phone follow the Accent and the Corner Style |

The two AIDL files under `home/src/main/aidl/` follow the same rule: each names only the calls Home answers or makes, with the numbers the platform gives them.
