# Privacy

H00K Photos Cloud v0.3 is a local Android provider. It declares no Internet permission and requests no Nextcloud credentials, contacts, location or broad media access. It only uses the Android Storage Access Framework read grant the user explicitly selects.

The app keeps a private catalog of document URIs, opaque identifiers, MIME types, sizes, modification times and relative folder paths. No originals are copied during indexing. It opens thumbnails and original files on demand through the existing document provider; the remote client and Android can cache data based on their own policies. A temporary generated thumbnail is removed after its read-only file descriptor is opened.

The Android photo picker grants a requesting application access only to media the user selects. That application may then upload the selected image or otherwise use it according to its own privacy policy. H00K does not control that app.

There are no ads, analytics, tracking libraries or backend services in this project. Diagnostic logs contain query counters and filter-state information, not file names or image content. Android backup is disabled for this app.

Use Remove folder access in the app to clear the private catalog and release the persisted read grant. Removing the app also removes its private storage. This never deletes original Nextcloud files. Disable H00K as the active Android cloud media provider separately.
