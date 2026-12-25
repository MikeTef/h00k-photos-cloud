# Optional developer activation (ADB)

Android restricts eligible cloud media providers. H00K is an experimental independent app and is not listed by Google. Reference: [Android CloudMediaProvider documentation](https://developer.android.com/guide/topics/providers/cloud-media-provider).

On devices supporting developer flag overrides, a user-authorized ADB connection can add only the H00K package to the existing list. No root is needed. This changes two specified Android configuration flags, not the global configuration sync. Preserve the existing list, and stop if your firmware rejects or resets the change.

Requirements: Android developer options and an authorized ADB connection to your own device. Verify the device identity using `adb devices -l`. Do not pair with unknown devices. In an `adb shell`, run the commands in [adb-enable.txt](adb-enable.txt). They append H00K without removing existing provider packages. Check both resulting lists. If the command is unsupported, the beta may not be usable on that device.

Open Android's cloud media app selection/settings from the photo picker and select H00K Photos Cloud. The system allows one active cloud provider at a time; other providers may remain available as choices. On a personally controlled test device, once the package is allowed, ADB also supports explicit selection:

```sh
adb shell content call --uri content://media --method set_cloud_provider --extra cloud_provider:s:net.h00k.photoscloud.media
adb shell content call --uri content://media --method get_cloud_provider
```

The first command chooses H00K; the second reads the active source. A successful response proves selection, not photo access or attachment functionality. Switch back through Android settings if desired, remove the folder grant in the app, and use [adb-disable.txt](adb-disable.txt) to remove only H00K from the allowlists. Record prior local overrides before editing if exact recovery is important. Do not disable global DeviceConfig sync. Turn off wireless debugging after the test if you do not need it.

Test with two nonprivate JPGs, preferably in a dedicated folder. No email needs to be sent to validate the attachment flow.
