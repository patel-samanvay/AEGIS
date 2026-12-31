package com.aegis.mobileforensics

val categories = linkedMapOf(
    "Camera" to "Capture images or video",
    "Microphone" to "Record sound",
    "Location" to "Estimate position or follow movement",
    "Contacts" to "Read or modify address books",
    "SMS" to "Access messages or send texts",
    "Call logs" to "Read or change call history",
    "Phone" to "Place calls or inspect phone state",
    "Storage" to "Read or write shared files and media",
    "Notifications" to "Display or inspect notifications",
    "Accessibility" to "Inspect screen content if enabled",
    "Overlay" to "Cover parts of other apps",
    "Device admin" to "Apply device policies if activated",
    "Background" to "Run work outside an active screen",
    "Other" to "Review the permission with its publisher"
)
fun category(p:String):String {
    val n = p.substringAfterLast('.')
    return when {
        "CAMERA" in n -> "Camera"
        "RECORD_AUDIO" in n -> "Microphone"
        "LOCATION" in n -> "Location"
        "CONTACTS" in n || "ACCOUNTS" in n -> "Contacts"
        "SMS" in n || "MMS" in n -> "SMS"
        "CALL_LOG" in n -> "Call logs"
        "PHONE" in n || "CALL" in n -> "Phone"
        "STORAGE" in n || "READ_MEDIA" in n -> "Storage"
        "NOTIFICATION" in n -> "Notifications"
        "ACCESSIBILITY" in n -> "Accessibility"
        "SYSTEM_ALERT_WINDOW" in n -> "Overlay"
        "DEVICE_ADMIN" in n -> "Device admin"
        "BACKGROUND" in n || "FOREGROUND_SERVICE" in n || "BOOT_COMPLETED" in n -> "Background"
        else -> "Other"
    }
}
fun permissionState(p:String, granted:Boolean?):String = when {
    p.startsWith("Capability:") || p.endsWith("SYSTEM_ALERT_WINDOW") ||
        p.endsWith("MANAGE_EXTERNAL_STORAGE") -> "Special access • state unknown"
    granted == null -> "Requested • grant unknown"
    granted -> "Requested • granted flag"
    else -> "Requested • no grant flag"
}
