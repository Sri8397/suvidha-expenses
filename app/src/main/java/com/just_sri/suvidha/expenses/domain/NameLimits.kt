package com.just_sri.suvidha.expenses.domain

/** One place for how long names may be. Longer names already saved are left as they are. */
internal object NameLimits {
    const val PERSON_NAME = 20
    const val USERNAME_MIN = 3
    const val USERNAME_MAX = 20
}
