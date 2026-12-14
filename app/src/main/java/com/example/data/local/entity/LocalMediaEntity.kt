package com.example.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.LocalMedia

@Entity(tableName = "local_media")
data class LocalMediaEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(index = true) val petId: String,
    val localFilePath: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val widthPx: Int,
    val heightPx: Int,
    val createdAtEpochMillis: Long
) {
    fun toDomain(): LocalMedia = LocalMedia(
        id = id,
        petId = petId,
        localFilePath = localFilePath,
        mimeType = mimeType,
        fileSizeBytes = fileSizeBytes,
        widthPx = widthPx,
        heightPx = heightPx,
        createdAtEpochMillis = createdAtEpochMillis
    )

    companion object {
        fun fromDomain(domain: LocalMedia): LocalMediaEntity = LocalMediaEntity(
            id = domain.id,
            petId = domain.petId,
            localFilePath = domain.localFilePath,
            mimeType = domain.mimeType,
            fileSizeBytes = domain.fileSizeBytes,
            widthPx = domain.widthPx,
            heightPx = domain.heightPx,
            createdAtEpochMillis = domain.createdAtEpochMillis
        )
    }
}
