package com.karthik.share

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlin.random.Random

class KarthikShareApp : Application() {
    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(
                NotificationChannel(
                    KarthikShareConstants.CHANNEL_ID,
                    "Live location sharing",
                    NotificationManager.IMPORTANCE_LOW
                ).apply { description = "Shows while you are sharing your live location." }
            )
        }
    }
}

object KarthikShareConstants {
    const val CHANNEL_ID = "karthik_share_location"
    const val NOTIF_ID = 4201
    const val UPDATE_INTERVAL_MS = 4000L
    /** A share is considered stale (the person stopped sharing) after this long with no update. */
    const val STALE_AFTER_MS = 45_000L
}

/** A short, easy-to-read, hard-to-collide code: 3 letters, a dash, 4 digits. e.g. KXD-7042 */
object KarthikCode {
    private val LETTERS = "ABCDEFGHJKLMNPQRSTUVWXYZ" // no I/O, avoids confusion with 1/0
    private val DIGITS = "0123456789"

    fun generate(): String {
        val l = (1..3).map { LETTERS[Random.nextInt(LETTERS.length)] }.joinToString("")
        val d = (1..4).map { DIGITS[Random.nextInt(DIGITS.length)] }.joinToString("")
        return "$l-$d"
    }

    fun normalize(input: String): String {
        val cleaned = input.trim().uppercase().filter { it.isLetterOrDigit() }
        if (cleaned.length != 7) return input.trim().uppercase()
        return cleaned.substring(0, 3) + "-" + cleaned.substring(3)
    }

    fun isValidShape(code: String): Boolean {
        val c = normalize(code)
        return Regex("^[A-Z]{3}-[0-9]{4}$").matches(c)
    }
}

@Entity(tableName = "saved_contacts")
data class KarthikContact(
    @PrimaryKey val code: String,
    val name: String,
    val addedAt: Long,
    val lastLat: Double? = null,
    val lastLng: Double? = null,
    val lastSeenAt: Long? = null,
    val colorIndex: Int = 0
)

@Dao
interface KarthikContactDao {
    @Query("SELECT * FROM saved_contacts ORDER BY addedAt DESC")
    suspend fun all(): List<KarthikContact>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(contact: KarthikContact)

    @Query("DELETE FROM saved_contacts WHERE code = :code")
    suspend fun delete(code: String)

    @Query("UPDATE saved_contacts SET lastLat = :lat, lastLng = :lng, lastSeenAt = :at WHERE code = :code")
    suspend fun updateLast(code: String, lat: Double, lng: Double, at: Long)
}

@Database(entities = [KarthikContact::class], version = 1, exportSchema = false)
abstract class KarthikShareDatabase : RoomDatabase() {
    abstract fun contactDao(): KarthikContactDao

    companion object {
        @Volatile
        private var instance: KarthikShareDatabase? = null

        fun obtain(context: Context): KarthikShareDatabase {
            val existing = instance
            if (existing != null) return existing
            return synchronized(this) {
                val again = instance
                if (again != null) {
                    again
                } else {
                    val created = Room.databaseBuilder(
                        context.applicationContext,
                        KarthikShareDatabase::class.java,
                        "karthik_share.db"
                    ).fallbackToDestructiveMigration().build()
                    instance = created
                    created
                }
            }
        }
    }
}

/** My own identity: a code generated once on first launch and kept forever on this device. */
class KarthikIdentity(context: Context) {
    private val sp = context.getSharedPreferences("karthik_share_prefs", Context.MODE_PRIVATE)

    val myCode: String
        get() {
            val existing = sp.getString("my_code", null)
            if (existing != null) return existing
            val fresh = KarthikCode.generate()
            sp.edit().putString("my_code", fresh).apply()
            return fresh
        }

    var myName: String
        get() = sp.getString("my_name", "") ?: ""
        set(value) = sp.edit().putString("my_name", value).apply()

    var sharingOn: Boolean
        get() = sp.getBoolean("sharing_on", false)
        set(value) = sp.edit().putBoolean("sharing_on", value).apply()
}
