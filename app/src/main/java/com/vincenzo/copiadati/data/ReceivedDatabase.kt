package com.vincenzo.copiadati.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

/**
 * Gli SMS e il registro chiamate ricevuti vengono salvati qui, dentro l'app:
 * Android non consente alle app di terze parti di scrivere nell'archivio SMS
 * o nel registro chiamate di sistema.
 */
@Entity(tableName = "received_sms")
data class ReceivedSmsEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val address: String,
    val body: String,
    val date: Long,
    val type: Int,
)

@Entity(tableName = "received_calls")
data class ReceivedCallEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val number: String,
    val type: Int,
    val date: Long,
    val durationSeconds: Long,
)

@Dao
interface ReceivedDao {
    @Query("SELECT * FROM received_sms ORDER BY date DESC")
    fun smsFlow(): Flow<List<ReceivedSmsEntity>>

    @Query("SELECT * FROM received_calls ORDER BY date DESC")
    fun callsFlow(): Flow<List<ReceivedCallEntity>>

    @Insert
    suspend fun insertSmsAll(items: List<ReceivedSmsEntity>)

    @Insert
    suspend fun insertCallsAll(items: List<ReceivedCallEntity>)

    @Query("DELETE FROM received_sms")
    suspend fun clearSms()

    @Query("DELETE FROM received_calls")
    suspend fun clearCalls()
}

@Database(
    entities = [ReceivedSmsEntity::class, ReceivedCallEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class ReceivedDatabase : RoomDatabase() {
    abstract fun dao(): ReceivedDao

    companion object {
        @Volatile
        private var INSTANCE: ReceivedDatabase? = null

        fun get(context: Context): ReceivedDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ReceivedDatabase::class.java,
                    "received.db",
                ).build().also { INSTANCE = it }
            }
    }
}
