package io.github.telegravity.nativetdlib

/**
 * Single entry point for the TDLib native library. The library is loaded lazily so an app
 * build without native artifacts starts normally and can explain the problem to the user.
 */
object NativeTdLib {
    const val LIBRARY_NAME: String = "tdjsonjava"

    private val status: NativeStatus by lazy {
        TdLibAvailability.probe { System.loadLibrary(LIBRARY_NAME) }
    }

    val isAvailable: Boolean
        get() = status is NativeStatus.Available

    val unavailableReason: String?
        get() = (status as? NativeStatus.Unavailable)?.reason
}
