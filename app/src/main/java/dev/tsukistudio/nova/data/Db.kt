package dev.tsukistudio.nova.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "proxy_profiles")
data class ProxyProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val protocol: String, // ProxyProtocol.name
    val host: String,
    val port: Int,
    val username: String? = null,
    /** Password encrypted with the Android Keystore via [CredentialVault]; never plaintext. */
    val passwordEnc: String? = null,
    val country: String? = null,
    val bypass: String? = null
)

@Entity(tableName = "connection_events")
data class ConnectionEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAt: Long,
    val endedAt: Long? = null,
    val label: String,
    val country: String,
    val protocol: String,
    val result: String // "connected" / "failed" / "cancelled"
)

@Entity(tableName = "server_health", primaryKeys = ["provider", "serverIp"])
data class ServerHealthEntity(
    val provider: String,
    val serverIp: String,
    val successCount: Int = 0,
    val failCount: Int = 0,
    val lastLatencyMs: Long = -1,
    val lastCheckedAt: Long = 0,
    val lastSuccessAt: Long = 0
)

@Entity(tableName = "wg_profiles")
data class WgProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val country: String,
    /** WireGuard config text. Contains a private key: encrypted via [CredentialVault]. */
    val configEnc: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface ProxyDao {
    @Query("SELECT * FROM proxy_profiles ORDER BY name")
    fun all(): Flow<List<ProxyProfileEntity>>

    @Insert
    suspend fun insert(p: ProxyProfileEntity): Long

    @Delete
    suspend fun delete(p: ProxyProfileEntity)
}

@Dao
interface EventDao {
    @Insert
    suspend fun insert(e: ConnectionEventEntity): Long

    @Query("SELECT * FROM connection_events ORDER BY startedAt DESC LIMIT 50")
    fun recent(): Flow<List<ConnectionEventEntity>>
}

@Dao
interface ServerHealthDao {
    @Insert
    suspend fun upsert(h: ServerHealthEntity)

    @Query("SELECT * FROM server_health WHERE provider = :provider AND serverIp = :ip")
    suspend fun get(provider: String, ip: String): ServerHealthEntity?
}

@Dao
interface WgProfileDao {
    @Query("SELECT * FROM wg_profiles ORDER BY createdAt DESC")
    fun all(): Flow<List<WgProfileEntity>>

    @Insert
    suspend fun insert(p: WgProfileEntity): Long

    @Delete
    suspend fun delete(p: WgProfileEntity)
}

@Database(
    entities = [
        ProxyProfileEntity::class,
        ConnectionEventEntity::class,
        ServerHealthEntity::class,
        WgProfileEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class NovaDb : RoomDatabase() {
    abstract fun proxies(): ProxyDao
    abstract fun events(): EventDao
    abstract fun health(): ServerHealthDao
    abstract fun wgProfiles(): WgProfileDao

    companion object {
        @Volatile private var instance: NovaDb? = null

        fun get(context: Context): NovaDb =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    NovaDb::class.java,
                    "nova.db"
                ).fallbackToDestructiveMigration().build().also { instance = it }
            }
    }
}
