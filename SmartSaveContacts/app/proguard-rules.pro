# Release config — minifyEnabled/shrinkResources are on for the release build type.
# Most AndroidX/Hilt/Room/Navigation libraries ship their own consumer rules and
# need nothing here. The two below don't:

# ZXing predates the AndroidX consumer-proguard-rules convention and ships none —
# keep it fully reachable so QR generation doesn't silently break under R8.
-keep class com.google.zxing.** { *; }

# libphonenumber loads its number metadata by resource path rather than
# reflection, so this is defensive rather than a known-required rule — but a
# silently broken extractor (the app's core function) would be severe and easy
# to miss in manual testing, so keep the whole package intact.
-keep class com.google.i18n.phonenumbers.** { *; }
