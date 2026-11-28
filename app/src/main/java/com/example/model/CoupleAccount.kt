package com.example.model

enum class CoupleUser(
    val key: String,
    val displayName: String,
    val username: String,
    val handle: String,
    val defaultBio: String
) {
    RION(
        key = "rion",
        displayName = "Rion",
        username = "Rion",
        handle = "@rion",
        defaultBio = "Capturing our favorite moments 💜"
    ),
    SYLVITA(
        key = "sylvita",
        displayName = "Sylvita",
        username = "Sylvita",
        handle = "@sylvita",
        defaultBio = "Just you, me & our little world 💙"
    );

    val partner: CoupleUser
        get() = if (this == RION) SYLVITA else RION

    companion object {
        fun fromKey(key: String?): CoupleUser? =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) }

        fun authenticateCredentials(username: String, password: String): CoupleUser? {
            val cleanUser = username.trim()
            return when {
                cleanUser.equals("Rion", ignoreCase = true) && password == "rion2009" -> RION
                cleanUser.equals("Sylvita", ignoreCase = true) && password == "sylvita2009" -> SYLVITA
                else -> null
            }
        }
    }
}
