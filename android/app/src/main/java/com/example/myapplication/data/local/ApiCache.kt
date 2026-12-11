package com.example.myapplication.data.local

import androidx.room.*
import com.example.myapplication.data.remote.CacheStore

@Entity(tableName = "api_cache")
data class ApiCacheEntity(@PrimaryKey val cacheKey: String, val json: String)
@Dao
interface ApiCacheDao {
    @Query("SELECT json FROM api_cache WHERE cacheKey = :key LIMIT 1") suspend fun get(key: String): String?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun put(entry: ApiCacheEntity)
}
class RoomCache(private val dao: ApiCacheDao) : CacheStore {
    override suspend fun get(key: String) = dao.get(key)
    override suspend fun put(key: String, json: String) = dao.put(ApiCacheEntity(key, json))
}
