package com.armishinwn.obsimonet.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "palettes")
data class PaletteEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val argbColor: Int,
    val scheme: String,
)

@Dao
interface PaletteDao {
    @Query("SELECT * FROM palettes ORDER BY id ASC")
    fun getAllPalettes(): Flow<List<PaletteEntity>>

    @Query("SELECT * FROM palettes WHERE id = :id")
    suspend fun getById(id: Int): PaletteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(palette: PaletteEntity): Long

    @Update
    suspend fun update(palette: PaletteEntity)

    @Delete
    suspend fun delete(palette: PaletteEntity)
}

@Database(entities = [PaletteEntity::class], version = 1, exportSchema = false)
abstract class ObsiMonetDatabase : androidx.room.RoomDatabase() {
    abstract fun paletteDao(): PaletteDao
}

class PaletteRepository(private val dao: PaletteDao) {
    fun getAllPalettes(): Flow<List<PaletteEntity>> = dao.getAllPalettes()
    suspend fun getById(id: Int): PaletteEntity? = dao.getById(id)
    suspend fun insert(palette: PaletteEntity): Long = dao.insert(palette)
    suspend fun update(palette: PaletteEntity) = dao.update(palette)
    suspend fun delete(palette: PaletteEntity) = dao.delete(palette)
}
