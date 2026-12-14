package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VaultItemDao {
    @Query("SELECT * FROM vault_items WHERE vaultId = :vaultId AND isTrashed = 0 ORDER BY createdAt DESC")
    fun getItemsForVaultFlow(vaultId: String): Flow<List<VaultItemEntity>>

    @Query("SELECT * FROM vault_items WHERE vaultId = :vaultId AND isTrashed = 0 ORDER BY createdAt DESC")
    suspend fun getItemsForVault(vaultId: String): List<VaultItemEntity>

    @Query("SELECT * FROM vault_items WHERE vaultId = :vaultId ORDER BY createdAt DESC")
    suspend fun getAllItemsForVault(vaultId: String): List<VaultItemEntity>

    @Query("SELECT * FROM vault_items WHERE vaultId = :vaultId AND isTrashed = 1 ORDER BY trashedAt DESC")
    fun getTrashedItemsForVaultFlow(vaultId: String): Flow<List<VaultItemEntity>>

    @Query("SELECT * FROM vault_items WHERE isTrashed = 1 ORDER BY trashedAt DESC")
    fun getAllTrashedItemsFlow(): Flow<List<VaultItemEntity>>

    @Query("SELECT * FROM vault_items WHERE isTrashed = 1 ORDER BY trashedAt DESC")
    suspend fun getAllTrashedItems(): List<VaultItemEntity>

    @Query("SELECT * FROM vault_items WHERE isTrashed = 1 AND trashedAt > 0 AND trashedAt < :cutoff")
    suspend fun getExpiredTrashedItems(cutoff: Long): List<VaultItemEntity>

    @Query("UPDATE vault_items SET isTrashed = 1, trashedAt = :time WHERE id = :id")
    suspend fun moveToTrash(id: String, time: Long)

    @Query("UPDATE vault_items SET isTrashed = 0, trashedAt = 0 WHERE id = :id")
    suspend fun restoreFromTrash(id: String)

    @Query("SELECT * FROM vault_items WHERE id = :id LIMIT 1")
    suspend fun getItemById(id: String): VaultItemEntity?

    @Query("SELECT COUNT(*) FROM vault_items WHERE vaultId = :vaultId AND isTrashed = 0")
    fun getItemCountForVaultFlow(vaultId: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM vault_items WHERE vaultId = :vaultId AND isTrashed = 1")
    fun getTrashedCountForVaultFlow(vaultId: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM vault_items WHERE isTrashed = 1")
    fun getTrashedCountFlow(): Flow<Int>

    @Query("SELECT COALESCE(SUM(sizeBytes), 0) FROM vault_items WHERE vaultId = :vaultId AND isTrashed = 0")
    fun getTotalStorageForVaultFlow(vaultId: String): Flow<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: VaultItemEntity)

    @Update
    suspend fun updateItem(item: VaultItemEntity)

    @Delete
    suspend fun deleteItem(item: VaultItemEntity)

    @Query("DELETE FROM vault_items WHERE vaultId = :vaultId")
    suspend fun deleteAllItemsInVault(vaultId: String)
}
