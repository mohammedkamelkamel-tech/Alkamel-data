package com.alkamel.networkvault.data.model

enum class DeviceCategory(
    val dbValue: String,
    val arabicLabel: String
) {
    MIKROTIK("MikroTik", "مايكروتك"),
    UBIQUITI("Ubiquiti", "يوبيكويتي"),
    ROUTER("Router", "راوتر"),
    FTP("FTP", "FTP"),
    WEBSITE("Website", "موقع ويب"),
    OTHER("Other", "أخرى");

    companion object {
        fun fromDbValue(value: String?): DeviceCategory {
            return entries.firstOrNull {
                it.dbValue.equals(value?.trim(), ignoreCase = true)
            } ?: OTHER
        }

        fun detectCategory(
            url: String,
            name: String = "",
            usernames: List<String> = emptyList()
        ): DeviceCategory {
            val lowerUrl = url.trim().lowercase()
            val lowerName = name.trim().lowercase()
            val lowerUsers = usernames.map { it.trim().lowercase() }

            if (lowerUrl.startsWith("ftp://") || lowerUrl.startsWith("ftps://") || lowerUrl.startsWith("sftp://") || lowerName.contains("ftp")) {
                return FTP
            }

            if (
                lowerUrl.contains("mynetname.net") ||
                lowerUrl.contains(":808") ||
                lowerUrl.contains(":8080") ||
                lowerUrl.contains(":82") ||
                lowerUrl.contains(":8291") ||
                lowerName.contains("mikrotik") ||
                lowerName.contains("مايكروتك") ||
                lowerName.contains("ميكروتك") ||
                lowerName.contains("winbox") ||
                lowerName.contains("دمج") ||
                lowerUsers.any { it == "sadmin" }
            ) {
                return MIKROTIK
            }

            if (
                lowerName.contains("ubiquiti") ||
                lowerName.contains("ubnt") ||
                lowerName.contains("nano") ||
                lowerName.contains("نانو") ||
                lowerName.contains("برج") ||
                lowerName.contains("airos") ||
                lowerName.contains("unifi") ||
                lowerName.contains("litebeam") ||
                lowerName.contains("powerbeam") ||
                lowerName.contains("rocket") ||
                lowerName.contains("mimosa") ||
                lowerUsers.any { it == "ubnt" }
            ) {
                return UBIQUITI
            }

            val privateIpRegex = Regex("""(^|//)(192\.168\.|10\.|172\.(1[6-9]|2\d|3[01])\.)""")
            if (privateIpRegex.containsMatchIn(lowerUrl)) {
                return if (lowerUrl.contains("192.168.") && (lowerName.contains("sector") || lowerName.contains("ap") || lowerName.contains("station"))) {
                    UBIQUITI
                } else {
                    ROUTER
                }
            }

            val anyIpRegex = Regex("""(^|//)(\d{1,3}\.){3}\d{1,3}(:\d+)?(/|$)""")
            if (anyIpRegex.containsMatchIn(lowerUrl)) {
                return ROUTER
            }

            if (lowerUrl.startsWith("http://") || lowerUrl.startsWith("https://") || lowerUrl.contains(".")) {
                return WEBSITE
            }

            return OTHER
        }
    }
}

enum class VaultFilter(val arabicLabel: String) {
    ALL("الكل"),
    FAVORITES("المفضلة"),
    MIKROTIK("MikroTik"),
    UBIQUITI("Ubiquiti"),
    ROUTER("راوتر"),
    WEBSITE("مواقع ويب"),
    FTP_OTHER("FTP / أخرى")
}
