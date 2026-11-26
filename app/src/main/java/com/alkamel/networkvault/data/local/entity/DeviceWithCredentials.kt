package com.alkamel.networkvault.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

data class DeviceWithCredentials(
    @Embedded
    val device: DeviceEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "deviceId"
    )
    val credentials: List<CredentialEntity>
)
